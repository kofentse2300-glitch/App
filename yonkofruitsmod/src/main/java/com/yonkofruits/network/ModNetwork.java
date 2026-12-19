package com.yonkofruits.network;

import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.capability.YonkoDataProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(YonkoFruitsMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int nextId = 0;

    private ModNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(nextId++, TriggerAbilityPacket.class, TriggerAbilityPacket::encode, TriggerAbilityPacket::decode, TriggerAbilityPacket::handle);
        CHANNEL.registerMessage(nextId++, CycleFormPacket.class, CycleFormPacket::encode, CycleFormPacket::decode, CycleFormPacket::handle);
        CHANNEL.registerMessage(nextId++, ToggleFlightPacket.class, ToggleFlightPacket::encode, ToggleFlightPacket::decode, ToggleFlightPacket::handle);
        CHANNEL.registerMessage(nextId++, SyncYonkoDataPacket.class, SyncYonkoDataPacket::encode, SyncYonkoDataPacket::decode, SyncYonkoDataPacket::handle);
        CHANNEL.registerMessage(nextId++, VfxBurstPacket.class, VfxBurstPacket::encode, VfxBurstPacket::decode, VfxBurstPacket::handle);
    }

    public static void syncToPlayer(ServerPlayer player) {
        player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            var state = cap.state();
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncYonkoDataPacket(
                    state.getFruit().getId(),
                    state.getFormIndex(),
                    state.isFlightActive(),
                    state.getEnergy(),
                    state.getCooldownsCopy(),
                    state.getShieldTicks()
            ));
        });
    }

    public static void broadcastVfx(ServerLevel level, VfxBurstPacket packet) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                packet.x(), packet.y(), packet.z(), 96.0, level.dimension()
        )), packet);
    }
}
