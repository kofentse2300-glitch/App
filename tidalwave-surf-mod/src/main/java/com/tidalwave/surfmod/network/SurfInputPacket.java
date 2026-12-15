package com.tidalwave.surfmod.network;

import com.tidalwave.surfmod.entity.AbstractSurfboardEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SurfInputPacket(
        float forward,
        float steer,
        boolean pump,
        boolean barrelTuck,
        int trickRequest
) {
    public static void encode(SurfInputPacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.forward);
        buf.writeFloat(msg.steer);
        buf.writeBoolean(msg.pump);
        buf.writeBoolean(msg.barrelTuck);
        buf.writeInt(msg.trickRequest);
    }

    public static SurfInputPacket decode(FriendlyByteBuf buf) {
        return new SurfInputPacket(
                buf.readFloat(),
                buf.readFloat(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readInt()
        );
    }

    public static void handle(SurfInputPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && player.getVehicle() instanceof AbstractSurfboardEntity board) {
                board.applyClientControl(msg.forward, msg.steer, msg.pump, msg.barrelTuck, msg.trickRequest);
            }
        });
        ctx.setPacketHandled(true);
    }
}
