package com.abyssalvoyage.network;

import com.abyssalvoyage.client.gui.ShipwrightScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Opens the wrench screen with the server-detected selection and an estimate of the result. */
public record OpenShipwrightScreenPacket(BlockPos anchor, BlockPos minPos, BlockPos maxPos, int blockCount,
                                         double estMass, int verdict, double draft) {
    public static void encode(OpenShipwrightScreenPacket p, FriendlyByteBuf buf) {
        buf.writeBlockPos(p.anchor);
        buf.writeBlockPos(p.minPos);
        buf.writeBlockPos(p.maxPos);
        buf.writeInt(p.blockCount);
        buf.writeDouble(p.estMass);
        buf.writeInt(p.verdict);
        buf.writeDouble(p.draft);
    }

    public static OpenShipwrightScreenPacket decode(FriendlyByteBuf buf) {
        return new OpenShipwrightScreenPacket(buf.readBlockPos(), buf.readBlockPos(), buf.readBlockPos(),
                buf.readInt(), buf.readDouble(), buf.readInt(), buf.readDouble());
    }

    public static void handle(OpenShipwrightScreenPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShipwrightScreen.open(pkt)));
        ctx.get().setPacketHandled(true);
    }
}
