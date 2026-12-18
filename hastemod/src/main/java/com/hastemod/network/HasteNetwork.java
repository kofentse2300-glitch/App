package com.hastemod.network;

import com.hastemod.HasteMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class HasteNetwork {
    private static final String PROTOCOL = "1";
    public static SimpleChannel CHANNEL;
    private static int packetId = 0;

    public static void register() {
        CHANNEL = NetworkRegistry.newSimpleChannel(
                new ResourceLocation(HasteMod.MODID, "main"),
                () -> PROTOCOL,
                PROTOCOL::equals,
                PROTOCOL::equals
        );

        CHANNEL.registerMessage(packetId++, HasteActionPacket.class,
                HasteActionPacket::encode, HasteActionPacket::decode, HasteActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(packetId++, HastePositionSyncPacket.class,
                HastePositionSyncPacket::encode, HastePositionSyncPacket::decode, HastePositionSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
