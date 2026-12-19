package com.thirdarm.network;

import com.thirdarm.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PettingStatePacket(int playerEntityId, int targetEntityId) {

    public static void encode(PettingStatePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.playerEntityId);
        buf.writeVarInt(msg.targetEntityId);
    }

    public static PettingStatePacket decode(FriendlyByteBuf buf) {
        return new PettingStatePacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(PettingStatePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT,
                () -> () -> ClientPacketHandler.handlePettingState(msg.playerEntityId, msg.targetEntityId)
        ));
        ctx.setPacketHandled(true);
    }
}
