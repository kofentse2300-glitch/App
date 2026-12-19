package com.thirdarm.network;

import com.thirdarm.PettingManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record StopPettingPacket() {

    public static void encode(StopPettingPacket msg, FriendlyByteBuf buf) {
        // No payload needed.
    }

    public static StopPettingPacket decode(FriendlyByteBuf buf) {
        return new StopPettingPacket();
    }

    public static void handle(StopPettingPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender != null) {
                PettingManager.stopPetting(sender, true);
            }
        });
        ctx.setPacketHandled(true);
    }
}
