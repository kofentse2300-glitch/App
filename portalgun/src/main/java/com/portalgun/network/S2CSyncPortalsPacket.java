package com.portalgun.network;

import com.portalgun.client.ClientPacketHandlers;
import com.portalgun.core.PortalData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record S2CSyncPortalsPacket(List<PortalData> portals) {
    public static void encode(S2CSyncPortalsPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.portals.size());
        for (PortalData p : msg.portals) {
            p.toBytes(buf);
        }
    }

    public static S2CSyncPortalsPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<PortalData> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(PortalData.fromBytes(buf));
        }
        return new S2CSyncPortalsPacket(list);
    }

    public static void handle(S2CSyncPortalsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSyncPortals(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
