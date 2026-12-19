package com.realballistics.network;

import com.realballistics.RealBallistics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class NetworkHandler {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RealBallistics.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private NetworkHandler() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, FireGunPacket.class,
                FireGunPacket::encode, FireGunPacket::decode, FireGunPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ReloadGunPacket.class,
                ReloadGunPacket::encode, ReloadGunPacket::decode, ReloadGunPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ToggleAdsPacket.class,
                ToggleAdsPacket::encode, ToggleAdsPacket::decode, ToggleAdsPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SyncMobTraumaPacket.class,
                SyncMobTraumaPacket::encode, SyncMobTraumaPacket::decode, SyncMobTraumaPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, SyncBlockDentPacket.class,
                SyncBlockDentPacket::encode, SyncBlockDentPacket::decode, SyncBlockDentPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, MuzzleFxPacket.class,
                MuzzleFxPacket::encode, MuzzleFxPacket::decode, MuzzleFxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
