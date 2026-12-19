package com.thirdarm;

import com.thirdarm.network.NetworkHandler;
import com.thirdarm.network.PettingStatePacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PettingManager {
    private static final double MAX_PET_DISTANCE_SQ = 5.5 * 5.5;
    private static final int HEART_INTERVAL_TICKS = 22;

    private static final Map<UUID, Integer> ACTIVE_TARGETS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> HEART_COOLDOWNS = new ConcurrentHashMap<>();

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(event.getTarget() instanceof Mob mob) || !mob.isAlive()) {
            return;
        }
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            if (event.getItemStack().isEmpty()) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        // Start petting from any angle without moving the player or holding the mob.
        startPetting(serverPlayer, mob);

        if (event.getItemStack().isEmpty()) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        Integer targetId = ACTIVE_TARGETS.get(id);
        if (targetId == null) {
            return;
        }

        Entity target = player.serverLevel().getEntity(targetId);
        if (!(target instanceof Mob mob)
                || !mob.isAlive()
                || !player.isAlive()
                || player.distanceToSqr(mob) > MAX_PET_DISTANCE_SQ) {
            stopPetting(player, false);
            return;
        }

        int cooldown = HEART_COOLDOWNS.getOrDefault(id, HEART_INTERVAL_TICKS) - 1;
        if (cooldown <= 0) {
            cooldown = HEART_INTERVAL_TICKS;
            ServerLevel level = player.serverLevel();
            level.sendParticles(
                    ParticleTypes.HEART,
                    mob.getX(),
                    mob.getY() + mob.getBbHeight() + 0.25,
                    mob.getZ(),
                    1,
                    0.25,
                    0.15,
                    0.25,
                    0.02
            );
        }
        HEART_COOLDOWNS.put(id, cooldown);
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer observer)) {
            return;
        }
        if (!(event.getTarget() instanceof ServerPlayer tracked)) {
            return;
        }
        Integer targetId = ACTIVE_TARGETS.get(tracked.getUUID());
        if (targetId != null) {
            NetworkHandler.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> observer),
                    new PettingStatePacket(tracked.getId(), targetId)
            );
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ACTIVE_TARGETS.remove(id);
        HEART_COOLDOWNS.remove(id);
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stopPetting(player, false);
        }
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stopPetting(player, false);
        }
    }

    public static void startPetting(ServerPlayer player, Mob mob) {
        UUID id = player.getUUID();
        ACTIVE_TARGETS.put(id, mob.getId());
        HEART_COOLDOWNS.put(id, 4);
        broadcastState(player, mob.getId());
        player.displayClientMessage(
                Component.literal("Petting " + mob.getName().getString() + " — press R to stop"),
                true
        );
    }

    public static void stopPetting(ServerPlayer player, boolean notify) {
        UUID id = player.getUUID();
        boolean wasActive = ACTIVE_TARGETS.remove(id) != null;
        HEART_COOLDOWNS.remove(id);
        if (wasActive) {
            broadcastState(player, -1);
            if (notify) {
                player.displayClientMessage(Component.literal("Stopped petting"), true);
            }
        }
    }

    private static void broadcastState(ServerPlayer player, int targetEntityId) {
        NetworkHandler.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new PettingStatePacket(player.getId(), targetEntityId)
        );
    }
}
