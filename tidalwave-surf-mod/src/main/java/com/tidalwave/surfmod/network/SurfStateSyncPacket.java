package com.tidalwave.surfmod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SurfStateSyncPacket(
        int boardEntityId,
        int riderEntityId,
        int animStateOrdinal,
        boolean inBarrel,
        int trickScore,
        float speedMetersPerSec
) {
    public static void encode(SurfStateSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.boardEntityId);
        buf.writeInt(msg.riderEntityId);
        buf.writeInt(msg.animStateOrdinal);
        buf.writeBoolean(msg.inBarrel);
        buf.writeInt(msg.trickScore);
        buf.writeFloat(msg.speedMetersPerSec);
    }

    public static SurfStateSyncPacket decode(FriendlyByteBuf buf) {
        return new SurfStateSyncPacket(
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readBoolean(),
                buf.readInt(),
                buf.readFloat()
        );
    }

    public static void handle(SurfStateSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.tidalwave.surfmod.client.ClientPacketHandler.handleSurfState(msg)));
        ctx.setPacketHandled(true);
    }
}
