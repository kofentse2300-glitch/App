package com.tacticalarmory.network;

import com.tacticalarmory.TacticalArmoryMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TacticalArmoryMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private static int nextId = 0;

    public static void register() {
        CHANNEL.registerMessage(nextId++, GunActionPacket.class,
                GunActionPacket::encode, GunActionPacket::decode, GunActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, SyncMobInjuryPacket.class,
                SyncMobInjuryPacket::encode, SyncMobInjuryPacket::decode, SyncMobInjuryPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, SyncBlockDentPacket.class,
                SyncBlockDentPacket::encode, SyncBlockDentPacket::decode, SyncBlockDentPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, GunShotFxPacket.class,
                GunShotFxPacket::encode, GunShotFxPacket::decode, GunShotFxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private ModNetwork() {}
}
