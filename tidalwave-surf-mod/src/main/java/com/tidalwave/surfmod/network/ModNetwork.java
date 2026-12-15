package com.tidalwave.surfmod.network;

import com.tidalwave.surfmod.TidalWaveMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TidalWaveMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    public static void register() {
        CHANNEL.messageBuilder(SurfInputPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SurfInputPacket::encode)
                .decoder(SurfInputPacket::decode)
                .consumerMainThread(SurfInputPacket::handle)
                .add();

        CHANNEL.messageBuilder(SurfStateSyncPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SurfStateSyncPacket::encode)
                .decoder(SurfStateSyncPacket::decode)
                .consumerMainThread(SurfStateSyncPacket::handle)
                .add();
    }

    private ModNetwork() {}
}
