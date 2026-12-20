package com.jujutsukaisen.network;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.jujutsukaisen.network.packet.AbilityInputC2SPacket;
import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import com.jujutsukaisen.network.packet.DomainSyncS2CPacket;
import com.jujutsukaisen.network.packet.PlayAnimationS2CPacket;
import com.jujutsukaisen.network.packet.SyncJujutsuDataS2CPacket;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(JujutsuKaisenMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;
    private static boolean registered = false;

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        CHANNEL.registerMessage(
                packetId++,
                SyncJujutsuDataS2CPacket.class,
                SyncJujutsuDataS2CPacket::encode,
                SyncJujutsuDataS2CPacket::decode,
                SyncJujutsuDataS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                CameraEffectS2CPacket.class,
                CameraEffectS2CPacket::encode,
                CameraEffectS2CPacket::decode,
                CameraEffectS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                VfxBurstS2CPacket.class,
                VfxBurstS2CPacket::encode,
                VfxBurstS2CPacket::decode,
                VfxBurstS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                PlayAnimationS2CPacket.class,
                PlayAnimationS2CPacket::encode,
                PlayAnimationS2CPacket::decode,
                PlayAnimationS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                DomainSyncS2CPacket.class,
                DomainSyncS2CPacket::encode,
                DomainSyncS2CPacket::decode,
                DomainSyncS2CPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                AbilityInputC2SPacket.class,
                AbilityInputC2SPacket::encode,
                AbilityInputC2SPacket::decode,
                AbilityInputC2SPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToTracking(Entity entity, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), packet);
    }

    public static void sendToNearby(Level level, double x, double y, double z, double radius, Object packet) {
        CHANNEL.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(x, y, z, radius, level.dimension())),
                packet
        );
    }

    private ModNetwork() {}
}
