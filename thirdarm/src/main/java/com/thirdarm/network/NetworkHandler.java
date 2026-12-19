package com.thirdarm.network;

import com.thirdarm.ThirdArmMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ThirdArmMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int nextId = 0;

    private NetworkHandler() {}

    public static void register() {
        CHANNEL.messageBuilder(PettingStatePacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PettingStatePacket::encode)
                .decoder(PettingStatePacket::decode)
                .consumerMainThread(PettingStatePacket::handle)
                .add();

        CHANNEL.messageBuilder(StopPettingPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StopPettingPacket::encode)
                .decoder(StopPettingPacket::decode)
                .consumerMainThread(StopPettingPacket::handle)
                .add();
    }
}
