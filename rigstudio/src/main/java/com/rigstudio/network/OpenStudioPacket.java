package com.rigstudio.network;

import com.rigstudio.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class OpenStudioPacket {
    public final int entityId;

    public OpenStudioPacket(int entityId) {
        this.entityId = entityId;
    }

    public static void encode(OpenStudioPacket pkt, FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.entityId);
    }

    public static OpenStudioPacket decode(FriendlyByteBuf buf) {
        return new OpenStudioPacket(buf.readVarInt());
    }

    public static void handle(OpenStudioPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.handleOpenStudio(pkt.entityId)));
        ctx.setPacketHandled(true);
    }
}
