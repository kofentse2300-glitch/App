package com.abyssalvoyage.network;

import com.abyssalvoyage.client.gui.ShipwrightScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record OpenShipwrightScreenPacket(BlockPos minPos, BlockPos maxPos, int blockCount, double estMass, double estBuoyancy) {
    public static void encode(OpenShipwrightScreenPacket p, FriendlyByteBuf buf) {
        buf.writeBlockPos(p.minPos);
        buf.writeBlockPos(p.maxPos);
        buf.writeInt(p.blockCount);
        buf.writeDouble(p.estMass);
        buf.writeDouble(p.estBuoyancy);
    }

    public static OpenShipwrightScreenPacket decode(FriendlyByteBuf buf) {
        return new OpenShipwrightScreenPacket(buf.readBlockPos(), buf.readBlockPos(),
                buf.readInt(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(OpenShipwrightScreenPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShipwrightScreen.open(pkt)));
        ctx.get().setPacketHandled(true);
    }
}
