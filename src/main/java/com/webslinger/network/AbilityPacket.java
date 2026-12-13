package com.webslinger.network;

import com.webslinger.server.AbilityHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: a gadget key was pressed (V = zip, B = web ball, J = spider-sense). */
public record AbilityPacket(byte ability) {
    public static final byte ZIP = 0;
    public static final byte WEB_BALL = 1;
    public static final byte SPIDER_SENSE = 2;

    public static void encode(AbilityPacket m, FriendlyByteBuf b) { b.writeByte(m.ability); }

    public static AbilityPacket decode(FriendlyByteBuf b) { return new AbilityPacket(b.readByte()); }

    public static void handle(AbilityPacket m, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer p = c.getSender();
        if (p != null) AbilityHandler.handle(p, m.ability);
        c.setPacketHandled(true);
    }
}
