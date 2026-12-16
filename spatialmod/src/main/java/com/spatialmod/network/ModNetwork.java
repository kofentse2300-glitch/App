package com.spatialmod.network;

import com.spatialmod.SpatialMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SpatialMod.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, CastPacket.class, CastPacket::encode, CastPacket::decode, CastPacket::handle);
        CHANNEL.registerMessage(id++, FxPacket.class, FxPacket::encode, FxPacket::decode, FxPacket::handle);
        CHANNEL.registerMessage(id++, CooldownPacket.class, CooldownPacket::encode, CooldownPacket::decode, CooldownPacket::handle);
    }

    public static void sendFx(ServerLevel level, FxPacket pkt, double x, double y, double z) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(x, y, z, 128, level.dimension())), pkt);
    }

    public static void sendCooldown(ServerPlayer sp, int ability, int ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new CooldownPacket(ability, ticks));
    }
}
