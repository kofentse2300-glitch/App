package com.realballistics.network;

import com.realballistics.ballistics.BallisticsEngine;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class FireGunPacket {
    private final boolean ads;

    public FireGunPacket(boolean ads) {
        this.ads = ads;
    }

    public static void encode(FireGunPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.ads);
    }

    public static FireGunPacket decode(FriendlyByteBuf buf) {
        return new FireGunPacket(buf.readBoolean());
    }

    public static void handle(FireGunPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                BallisticsEngine.handleServerFire(player, msg.ads);
            }
        });
        ctx.setPacketHandled(true);
    }
}
