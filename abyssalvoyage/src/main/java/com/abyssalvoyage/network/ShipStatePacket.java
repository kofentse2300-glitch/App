package com.abyssalvoyage.network;

import com.abyssalvoyage.client.ClientShipSupport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Authoritative ship pose sent to trackers every tick. */
public record ShipStatePacket(int id, double x, double y, double z, float qx, float qy, float qz, float qw,
                              float steer, float throttle) {
    public static void encode(ShipStatePacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.id);
        buf.writeDouble(p.x); buf.writeDouble(p.y); buf.writeDouble(p.z);
        buf.writeFloat(p.qx); buf.writeFloat(p.qy); buf.writeFloat(p.qz); buf.writeFloat(p.qw);
        buf.writeFloat(p.steer); buf.writeFloat(p.throttle);
    }

    public static ShipStatePacket decode(FriendlyByteBuf buf) {
        return new ShipStatePacket(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(ShipStatePacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientShipSupport.applyState(p)));
        ctx.get().setPacketHandled(true);
    }
}
