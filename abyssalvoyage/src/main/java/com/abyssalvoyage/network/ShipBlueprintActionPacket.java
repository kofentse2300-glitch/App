package com.abyssalvoyage.network;

import com.abyssalvoyage.item.ShipwrightWrenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ShipBlueprintActionPacket(BlockPos minPos, BlockPos maxPos, String shipName, boolean confirmPack) {
    public static void encode(ShipBlueprintActionPacket p, FriendlyByteBuf buf) {
        buf.writeBlockPos(p.minPos);
        buf.writeBlockPos(p.maxPos);
        buf.writeUtf(p.shipName == null ? "Custom Vessel" : p.shipName, 32);
        buf.writeBoolean(p.confirmPack);
    }

    public static ShipBlueprintActionPacket decode(FriendlyByteBuf buf) {
        return new ShipBlueprintActionPacket(buf.readBlockPos(), buf.readBlockPos(), buf.readUtf(32), buf.readBoolean());
    }

    public static void handle(ShipBlueprintActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (pkt.confirmPack) {
                ShipwrightWrenchItem.confirmAndPackShip(player, pkt.minPos, pkt.maxPos, pkt.shipName);
            } else {
                ShipwrightWrenchItem.updateSelection(player, pkt.minPos, pkt.maxPos);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
