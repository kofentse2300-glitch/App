package com.rigstudio;

import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.RigState;
import com.rigstudio.network.RigNetwork;
import com.rigstudio.network.SyncClipPacket;
import com.rigstudio.network.SyncRigStatePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class RigStudioServerEvents {
    private static final int MAX_CACHED_CLIPS = 128;
    private static final Map<String, String> SYNCED_CLIPS = Collections.synchronizedMap(
            new LinkedHashMap<>(32, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > MAX_CACHED_CLIPS;
                }
            }
    );

    private RigStudioServerEvents() {
    }

    public static boolean canEdit(ServerPlayer sender, LivingEntity target) {
        if (sender == null || target == null) {
            return false;
        }
        if (sender == target) {
            return true;
        }
        if (!(target instanceof Player)) {
            return true;
        }
        return sender.hasPermissions(2);
    }

    public static RigState getState(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(RigState.NBT_KEY, CompoundTag.TAG_COMPOUND)) {
            return new RigState();
        }
        return RigState.fromTag(data.getCompound(RigState.NBT_KEY));
    }

    public static void applyState(LivingEntity entity, RigState next) {
        RigState copy = next != null ? next.copy() : new RigState();
        if (!copy.rigged) {
            copy.frozen = false;
            copy.playing = false;
        }
        entity.getPersistentData().put(RigState.NBT_KEY, copy.toTag());
        if (entity instanceof Mob mob) {
            mob.setNoAi(copy.rigged && copy.frozen);
        }
        if (!entity.level().isClientSide) {
            RigNetwork.sendToTrackingAndSelf(entity, new SyncRigStatePacket(entity.getId(), copy));
        }
    }

    public static void syncToPlayer(ServerPlayer player, LivingEntity target) {
        RigState state = getState(target);
        if (state.rigged) {
            RigNetwork.sendToPlayer(player, new SyncRigStatePacket(target.getId(), state));
        }
    }

    public static void cacheSyncedClip(String name, String json) {
        if (name == null || json == null || json.isBlank()) {
            return;
        }
        SYNCED_CLIPS.put(AnimationClip.sanitizeName(name), json);
    }

    public static Map<String, String> getSyncedClipsSnapshot() {
        synchronized (SYNCED_CLIPS) {
            return new LinkedHashMap<>(SYNCED_CLIPS);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer sp && event.getTarget() instanceof LivingEntity living) {
            syncToPlayer(sp, living);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncToPlayer(sp, sp);
            for (Map.Entry<String, String> entry : getSyncedClipsSnapshot().entrySet()) {
                RigNetwork.sendToPlayer(sp, new SyncClipPacket(entry.getKey(), entry.getValue()));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer next && event.getOriginal() instanceof ServerPlayer old) {
            RigState prev = getState(old);
            if (prev.rigged) {
                next.getPersistentData().put(RigState.NBT_KEY, prev.toTag());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncToPlayer(sp, sp);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        SYNCED_CLIPS.clear();
    }
}
