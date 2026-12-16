package com.wingmod.network;

import com.wingmod.WingMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WingMod.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, SyncPacket::handle);
        CHANNEL.registerMessage(id++, ClientStatePacket.class, ClientStatePacket::encode, ClientStatePacket::decode, ClientStatePacket::handle);
        CHANNEL.registerMessage(id++, ImpactPacket.class, ImpactPacket::encode, ImpactPacket::decode, ImpactPacket::handle);
    }
}
