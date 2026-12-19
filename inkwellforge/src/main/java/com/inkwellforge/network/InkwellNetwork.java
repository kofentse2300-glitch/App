package com.inkwellforge.network;

import com.inkwellforge.InkwellForgeMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class InkwellNetwork {
    private static final String PROTOCOL = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(InkwellForgeMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int nextId = 0;

    public static void register() {
        CHANNEL.registerMessage(nextId++, C2SActionPacket.class,
                C2SActionPacket::encode, C2SActionPacket::decode, C2SActionPacket::handle);
        CHANNEL.registerMessage(nextId++, S2CArenaStatePacket.class,
                S2CArenaStatePacket::encode, S2CArenaStatePacket::decode, S2CArenaStatePacket::handle);
        CHANNEL.registerMessage(nextId++, S2CVfxPopupPacket.class,
                S2CVfxPopupPacket::encode, S2CVfxPopupPacket::decode, S2CVfxPopupPacket::handle);
        CHANNEL.registerMessage(nextId++, S2CPlayerAnimPacket.class,
                S2CPlayerAnimPacket::encode, S2CPlayerAnimPacket::decode, S2CPlayerAnimPacket::handle);
        CHANNEL.registerMessage(nextId++, S2CSpawnVfxPacket.class,
                S2CSpawnVfxPacket::encode, S2CSpawnVfxPacket::decode, S2CSpawnVfxPacket::handle);
    }

    private InkwellNetwork() {}
}
