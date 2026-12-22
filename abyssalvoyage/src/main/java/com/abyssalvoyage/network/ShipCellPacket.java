package com.abyssalvoyage.network;

import com.abyssalvoyage.client.ClientShipSupport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** A hull block was destroyed. */
public record ShipCellPacket(int id, int cell) {
    public static void encode(ShipCellPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.id);
        buf.writeVarInt(p.cell);
    }

    public static ShipCellPacket decode(FriendlyByteBuf buf) {
        return new ShipCellPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ShipCellPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientShipSupport.removeCell(p)));
        ctx.get().setPacketHandled(true);
    }
}
