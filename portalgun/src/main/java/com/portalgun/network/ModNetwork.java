package com.portalgun.network;

import com.portalgun.PortalGunMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(PortalGunMod.MOD_ID, "main"),
        () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private ModNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, C2SFirePortalPacket.class,
            C2SFirePortalPacket::encode, C2SFirePortalPacket::decode, C2SFirePortalPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, C2SReloadPortalsPacket.class,
            C2SReloadPortalsPacket::encode, C2SReloadPortalsPacket::decode, C2SReloadPortalsPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, C2SPortalCrossPacket.class,
            C2SPortalCrossPacket::encode, C2SPortalCrossPacket::decode, C2SPortalCrossPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, S2CSyncPortalsPacket.class,
            S2CSyncPortalsPacket::encode, S2CSyncPortalsPacket::decode, S2CSyncPortalsPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CPortalTeleportPacket.class,
            S2CPortalTeleportPacket::encode, S2CPortalTeleportPacket::decode, S2CPortalTeleportPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CPortalGunAnimPacket.class,
            S2CPortalGunAnimPacket::encode, S2CPortalGunAnimPacket::decode, S2CPortalGunAnimPacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CPortalFizzlePacket.class,
            S2CPortalFizzlePacket::encode, S2CPortalFizzlePacket::decode, S2CPortalFizzlePacket::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
