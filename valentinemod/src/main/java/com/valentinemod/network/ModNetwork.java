package com.valentinemod.network;

import com.valentinemod.core.ValentineConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ValentineConstants.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private static int nextId = 0;

    public static void register() {
        CHANNEL.registerMessage(nextId++, C2SEmotePacket.class,
                C2SEmotePacket::encode, C2SEmotePacket::decode, C2SEmotePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CPlayAnimPacket.class,
                S2CPlayAnimPacket::encode, S2CPlayAnimPacket::decode, S2CPlayAnimPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CSpawnVfxPacket.class,
                S2CSpawnVfxPacket::encode, S2CSpawnVfxPacket::decode, S2CSpawnVfxPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void playAnimNear(ServerPlayer player, String animName, int fadeTicks) {
        S2CPlayAnimPacket pkt = new S2CPlayAnimPacket(player.getId(), animName, fadeTicks);
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), pkt);
    }

    public static void spawnVfxNear(ServerLevel level, Vec3 pos, int vfxType, int variant) {
        S2CSpawnVfxPacket pkt = new S2CSpawnVfxPacket(pos.x, pos.y, pos.z, vfxType, variant);
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                pos.x, pos.y, pos.z, 48.0, level.dimension())), pkt);
    }

    private ModNetwork() {}
}
