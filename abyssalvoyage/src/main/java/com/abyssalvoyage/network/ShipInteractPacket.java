package com.abyssalvoyage.network;

import com.abyssalvoyage.entity.CustomShipEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The player right-clicked a block of a ship (ships are not pickable entities, so the client raycasts). */
public record ShipInteractPacket(int shipId, int cell) {
    public static void encode(ShipInteractPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.shipId);
        buf.writeVarInt(p.cell);
    }

    public static ShipInteractPacket decode(FriendlyByteBuf buf) {
        return new ShipInteractPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ShipInteractPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) return;
            Entity e = sender.level().getEntity(p.shipId);
            if (e instanceof CustomShipEntity ship) ship.handleInteract(sender, p.cell);
        });
        ctx.get().setPacketHandled(true);
    }
}
