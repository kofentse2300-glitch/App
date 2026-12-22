package com.abyssalvoyage.network;

import com.abyssalvoyage.entity.CustomShipEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ShipControlPacket(float throttle, float steer, float dive) {
    public static void encode(ShipControlPacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.throttle);
        buf.writeFloat(p.steer);
        buf.writeFloat(p.dive);
    }

    public static ShipControlPacket decode(FriendlyByteBuf buf) {
        return new ShipControlPacket(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(ShipControlPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.getVehicle() instanceof CustomShipEntity ship) {
                ship.setHelmInput(pkt.throttle, -pkt.steer, pkt.dive);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
