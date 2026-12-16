package com.apexsupercars.network;

import com.apexsupercars.ApexSupercarsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ApexSupercarsMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, CarInputPacket.class, CarInputPacket::encode, CarInputPacket::decode, CarInputPacket::handle);
        CHANNEL.registerMessage(id++, MobFlattenPacket.class, MobFlattenPacket::encode, MobFlattenPacket::decode, MobFlattenPacket::handle);
        CHANNEL.registerMessage(id++, CheatActionPacket.class, CheatActionPacket::encode, CheatActionPacket::decode, CheatActionPacket::handle);
        CHANNEL.registerMessage(id++, DismountCarPacket.class, DismountCarPacket::encode, DismountCarPacket::decode, DismountCarPacket::handle);
    }

    public static void sendFlatten(ServerLevel level, int entityId, int durationTicks, double x, double y, double z) {
        CHANNEL.send(PacketDistributor.NEAR.with(
                () -> new PacketDistributor.TargetPoint(x, y, z, 96.0, level.dimension())),
                new MobFlattenPacket(entityId, durationTicks));
    }
}
