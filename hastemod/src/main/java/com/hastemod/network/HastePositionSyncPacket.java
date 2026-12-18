package com.hastemod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HastePositionSyncPacket {
    public final double x, y, z;
    public final boolean active;

    public HastePositionSyncPacket(double x, double y, double z, boolean active) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.active = active;
    }

    public static void encode(HastePositionSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeBoolean(msg.active);
    }

    public static HastePositionSyncPacket decode(FriendlyByteBuf buf) {
        return new HastePositionSyncPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean());
    }

    public static void handle(HastePositionSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                if (msg.active) {
                    player.setNoGravity(true);
                    player.fallDistance = 0.0f;
                    player.setDeltaMovement(0, 0, 0);
                    player.setPos(msg.x, msg.y, msg.z);
                    player.hasImpulse = true;
                } else {
                    player.setNoGravity(false);
                    player.fallDistance = 0.0f;
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
