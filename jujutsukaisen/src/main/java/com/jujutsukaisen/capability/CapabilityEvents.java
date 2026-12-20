package com.jujutsukaisen.capability;

import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.network.packet.SyncJujutsuDataS2CPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class CapabilityEvents {
    private static final int PERIODIC_SYNC_INTERVAL = 5;

    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerJujutsuData.class);
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player player) {
            if (!player.getCapability(PlayerJujutsuDataProvider.CAPABILITY).isPresent()) {
                PlayerJujutsuDataProvider provider = new PlayerJujutsuDataProvider();
                event.addCapability(PlayerJujutsuDataProvider.IDENTIFIER, provider);
                event.addListener(provider::invalidate);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(oldData ->
                event.getEntity().getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(newData ->
                        newData.copyFrom(oldData)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncToSelfAndTrackers(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncToSelfAndTrackers(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncToSelfAndTrackers(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer tracker) {
            target.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data ->
                    ModNetwork.sendToPlayer(tracker, new SyncJujutsuDataS2CPacket(target.getId(), data.saveNBTData())));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        player.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data -> {
            boolean importantChange = data.tick();
            boolean periodicSync = player.tickCount % PERIODIC_SYNC_INTERVAL == 0;
            if (importantChange || (data.isDirty() && periodicSync)) {
                syncToSelfAndTrackers(player, data);
                data.clearDirty();
            }
        });
    }

    public static void syncToSelfAndTrackers(ServerPlayer player) {
        player.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data -> {
            syncToSelfAndTrackers(player, data);
            data.clearDirty();
        });
    }

    public static void syncToSelfAndTrackers(ServerPlayer player, PlayerJujutsuData data) {
        SyncJujutsuDataS2CPacket packet = new SyncJujutsuDataS2CPacket(player.getId(), data.saveNBTData());
        ModNetwork.sendToPlayer(player, packet);
        ModNetwork.sendToTracking(player, packet);
    }

    private CapabilityEvents() {}
}
