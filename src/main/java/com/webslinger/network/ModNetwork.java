package com.webslinger.network;

import com.webslinger.WebSlingerMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private ModNetwork() {}

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WebSlingerMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(SwingPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SwingPacket::encode).decoder(SwingPacket::decode)
                .consumerMainThread(SwingPacket::handle).add();
        CHANNEL.messageBuilder(AbilityPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AbilityPacket::encode).decoder(AbilityPacket::decode)
                .consumerMainThread(AbilityPacket::handle).add();
        CHANNEL.messageBuilder(SwingSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SwingSyncPacket::encode).decoder(SwingSyncPacket::decode)
                .consumerMainThread(SwingSyncPacket::handle).add();
    }
}
