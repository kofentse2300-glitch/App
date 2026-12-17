package com.blockbody.network;

import com.blockbody.BlockBodyMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BlockBodyMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private ModNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncBodyStateS2CPacket.class,
                SyncBodyStateS2CPacket::encode, SyncBodyStateS2CPacket::decode, SyncBodyStateS2CPacket::handle);
        CHANNEL.registerMessage(id++, OpenBodyMenuC2SPacket.class,
                OpenBodyMenuC2SPacket::encode, OpenBodyMenuC2SPacket::decode, OpenBodyMenuC2SPacket::handle);
    }

    public static void syncToTrackingAndSelf(ServerPlayer player, SyncBodyStateS2CPacket pkt) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), pkt);
    }

    public static void syncToPlayer(ServerPlayer target, SyncBodyStateS2CPacket pkt) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> target), pkt);
    }
}
