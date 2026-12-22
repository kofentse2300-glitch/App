package com.abyssalvoyage.network;

import com.abyssalvoyage.item.ShipwrightWrenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Wrench screen actions. action: 0 = preview (re-estimate), 1 = pack, 2 = cancel. */
public record ShipBlueprintActionPacket(int action, BlockPos anchor, BlockPos minPos, BlockPos maxPos,
                                        String shipName, boolean connectedOnly, boolean skipTerrain) {
    public static void encode(ShipBlueprintActionPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action);
        buf.writeBlockPos(p.anchor);
        buf.writeBlockPos(p.minPos);
        buf.writeBlockPos(p.maxPos);
        buf.writeUtf(p.shipName == null ? "Custom Vessel" : p.shipName, 32);
        buf.writeBoolean(p.connectedOnly);
        buf.writeBoolean(p.skipTerrain);
    }

    public static ShipBlueprintActionPacket decode(FriendlyByteBuf buf) {
        return new ShipBlueprintActionPacket(buf.readVarInt(), buf.readBlockPos(), buf.readBlockPos(),
                buf.readBlockPos(), buf.readUtf(32), buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(ShipBlueprintActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            ShipwrightWrenchItem.handleAction(player, pkt);
        });
        ctx.get().setPacketHandled(true);
    }
}
