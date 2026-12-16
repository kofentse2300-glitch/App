package com.wingmod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: crash landing or wall impact at glide speed. */
public class ImpactPacket {
    public final float amount;
    public final boolean wall;

    public ImpactPacket(float amount, boolean wall) {
        this.amount = amount;
        this.wall = wall;
    }

    public static void encode(ImpactPacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.amount);
        buf.writeBoolean(p.wall);
    }

    public static ImpactPacket decode(FriendlyByteBuf buf) {
        return new ImpactPacket(buf.readFloat(), buf.readBoolean());
    }

    public static void handle(ImpactPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sp = c.getSender();
            if (sp == null) return;
            float a = Math.max(0f, Math.min(p.amount, 20f));
            if (a >= 1f) {
                sp.hurt(p.wall ? sp.damageSources().flyIntoWall() : sp.damageSources().fall(), a);
            }
        });
        c.setPacketHandled(true);
    }
}
