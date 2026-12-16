package com.manhuntmod.network;

import com.manhuntmod.ManhuntMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ManhuntMod.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, ManhuntActionPacket.class, ManhuntActionPacket::encode, ManhuntActionPacket::decode, ManhuntActionPacket::handle);
        CHANNEL.registerMessage(id++, ManhuntStatusPacket.class, ManhuntStatusPacket::encode, ManhuntStatusPacket::decode, ManhuntStatusPacket::handle);
        CHANNEL.registerMessage(id++, GunFirePacket.class, GunFirePacket::encode, GunFirePacket::decode, GunFirePacket::handle);
        CHANNEL.registerMessage(id++, GunReloadPacket.class, GunReloadPacket::encode, GunReloadPacket::decode, GunReloadPacket::handle);
        CHANNEL.registerMessage(id++, ShieldBashPacket.class, ShieldBashPacket::encode, ShieldBashPacket::decode, ShieldBashPacket::handle);
        CHANNEL.registerMessage(id++, ShieldTogglePacket.class, ShieldTogglePacket::encode, ShieldTogglePacket::decode, ShieldTogglePacket::handle);
        CHANNEL.registerMessage(id++, FxPacket.class, FxPacket::encode, FxPacket::decode, FxPacket::handle);
    }

    public static void sendToPlayer(ServerPlayer sp, Object pkt) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), pkt);
    }

    public static void sendNear(ServerLevel level, Object pkt, double x, double y, double z, double range) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(x, y, z, range, level.dimension())), pkt);
    }
}
