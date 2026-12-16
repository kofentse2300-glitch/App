package com.apexsupercars.network;

import com.apexsupercars.entity.SupercarEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CarInputPacket(float throttle, float steer, boolean brake, boolean boost, boolean climb, boolean horn) {
    public static void encode(CarInputPacket pkt, FriendlyByteBuf buf) {
        buf.writeFloat(pkt.throttle);
        buf.writeFloat(pkt.steer);
        buf.writeBoolean(pkt.brake);
        buf.writeBoolean(pkt.boost);
        buf.writeBoolean(pkt.climb);
        buf.writeBoolean(pkt.horn);
    }

    public static CarInputPacket decode(FriendlyByteBuf buf) {
        return new CarInputPacket(
                buf.readFloat(),
                buf.readFloat(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean());
    }

    public static void handle(CarInputPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sp = c.getSender();
            if (sp != null && sp.getVehicle() instanceof SupercarEntity car && car.getControllingPassenger() == sp) {
                car.setDriverInputs(pkt.throttle, pkt.steer, pkt.brake, pkt.boost, pkt.climb, pkt.horn);
            }
        });
        c.setPacketHandled(true);
    }
}
