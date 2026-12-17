package com.grandlinefruits.network;

import com.grandlinefruits.GrandLineFruitsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NetworkHandler {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GrandLineFruitsMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int id = 0;

    public static void register() {
        CHANNEL.registerMessage(id++, SyncDevilFruitPacket.class,
                SyncDevilFruitPacket::encode, SyncDevilFruitPacket::decode, SyncDevilFruitPacket::handle);
        CHANNEL.registerMessage(id++, UseAbilityPacket.class,
                UseAbilityPacket::encode, UseAbilityPacket::decode, UseAbilityPacket::handle);
        CHANNEL.registerMessage(id++, TransformGearPacket.class,
                TransformGearPacket::encode, TransformGearPacket::decode, TransformGearPacket::handle);
        CHANNEL.registerMessage(id++, ComboAttackPacket.class,
                ComboAttackPacket::encode, ComboAttackPacket::decode, ComboAttackPacket::handle);
        CHANNEL.registerMessage(id++, PlayPlayerAnimPacket.class,
                PlayPlayerAnimPacket::encode, PlayPlayerAnimPacket::decode, PlayPlayerAnimPacket::handle);
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToTrackingAndSelf(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }
}
