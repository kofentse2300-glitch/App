package com.apexsupercars.network;

import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.server.ServerEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record DismountCarPacket() {
    public static void encode(DismountCarPacket pkt, FriendlyByteBuf buf) {}

    public static DismountCarPacket decode(FriendlyByteBuf buf) {
        return new DismountCarPacket();
    }

    public static void handle(DismountCarPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sp = c.getSender();
            if (sp != null && sp.getVehicle() instanceof SupercarEntity) {
                ServerEvents.allowExplicitDismount(sp);
                sp.stopRiding();
            }
        });
        c.setPacketHandled(true);
    }
}
