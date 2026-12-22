package com.abyssalvoyage.network;

import com.abyssalvoyage.item.DivingGear;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TetherPullPacket() {
    public static void encode(TetherPullPacket p, FriendlyByteBuf buf) {}

    public static TetherPullPacket decode(FriendlyByteBuf buf) {
        return new TetherPullPacket();
    }

    public static void handle(TetherPullPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (ctx.get().getSender() != null) DivingGear.pull(ctx.get().getSender());
        });
        ctx.get().setPacketHandled(true);
    }
}
