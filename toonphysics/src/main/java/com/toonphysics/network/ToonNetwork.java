package com.toonphysics.network;

import com.toonphysics.ToonPhysicsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ToonNetwork {
    private static final String PROTOCOL = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.registerMessage(id++, AbilityActionC2SPacket.class,
                AbilityActionC2SPacket::encode, AbilityActionC2SPacket::decode, AbilityActionC2SPacket::handle);
        CHANNEL.registerMessage(id++, SyncCartoonStateS2CPacket.class,
                SyncCartoonStateS2CPacket::encode, SyncCartoonStateS2CPacket::decode, SyncCartoonStateS2CPacket::handle);
        CHANNEL.registerMessage(id++, SyncStudioConfigS2CPacket.class,
                SyncStudioConfigS2CPacket::encode, SyncStudioConfigS2CPacket::decode, SyncStudioConfigS2CPacket::handle);
        CHANNEL.registerMessage(id++, UpdateStudioConfigC2SPacket.class,
                UpdateStudioConfigC2SPacket::encode, UpdateStudioConfigC2SPacket::decode, UpdateStudioConfigC2SPacket::handle);
        CHANNEL.registerMessage(id++, PlaceDoodleC2SPacket.class,
                PlaceDoodleC2SPacket::encode, PlaceDoodleC2SPacket::decode, PlaceDoodleC2SPacket::handle);
        CHANNEL.registerMessage(id++, TunnelTraverseS2CPacket.class,
                TunnelTraverseS2CPacket::encode, TunnelTraverseS2CPacket::decode, TunnelTraverseS2CPacket::handle);
        CHANNEL.registerMessage(id++, CameraKickS2CPacket.class,
                CameraKickS2CPacket::encode, CameraKickS2CPacket::decode, CameraKickS2CPacket::handle);
        CHANNEL.registerMessage(id++, ComicPopS2CPacket.class,
                ComicPopS2CPacket::encode, ComicPopS2CPacket::decode, ComicPopS2CPacket::handle);
    }

    private ToonNetwork() {}
}
