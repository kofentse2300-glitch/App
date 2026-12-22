package com.abyssalvoyage.network;

import com.abyssalvoyage.AbyssalVoyageMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AbyssalVoyageMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static int nextId = 0;

    private ModNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(nextId++, WeatherSyncPacket.class, WeatherSyncPacket::encode, WeatherSyncPacket::decode, WeatherSyncPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, FishingStatePacket.class, FishingStatePacket::encode, FishingStatePacket::decode, FishingStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, ReelPulsePacket.class, ReelPulsePacket::encode, ReelPulsePacket::decode, ReelPulsePacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, ShipControlPacket.class, ShipControlPacket::encode, ShipControlPacket::decode, ShipControlPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, OpenShipwrightScreenPacket.class, OpenShipwrightScreenPacket::encode, OpenShipwrightScreenPacket::decode, OpenShipwrightScreenPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, ShipBlueprintActionPacket.class, ShipBlueprintActionPacket::encode, ShipBlueprintActionPacket::decode, ShipBlueprintActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, ShipStatePacket.class, ShipStatePacket::encode, ShipStatePacket::decode, ShipStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, ShipCellPacket.class, ShipCellPacket::encode, ShipCellPacket::decode, ShipCellPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, ShipInteractPacket.class, ShipInteractPacket::encode, ShipInteractPacket::decode, ShipInteractPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, PlayerAnimSyncPacket.class, PlayerAnimSyncPacket::encode, PlayerAnimSyncPacket::decode, PlayerAnimSyncPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, TetherPullPacket.class, TetherPullPacket::encode, TetherPullPacket::decode, TetherPullPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendToAll(Object pkt) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), pkt);
    }

    public static void sendToPlayer(Object pkt, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), pkt);
    }

    public static void sendToServer(Object pkt) {
        CHANNEL.sendToServer(pkt);
    }

    public static void sendToTracking(Object pkt, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), pkt);
    }
}
