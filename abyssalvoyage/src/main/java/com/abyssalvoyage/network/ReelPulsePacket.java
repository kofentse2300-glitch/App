package com.abyssalvoyage.network;

import com.abyssalvoyage.entity.DeepseaBobberEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ReelPulsePacket() {
    public static void encode(ReelPulsePacket p, FriendlyByteBuf buf) {}
    public static ReelPulsePacket decode(FriendlyByteBuf buf) { return new ReelPulsePacket(); }

    public static void handle(ReelPulsePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            DeepseaBobberEntity bobber = DeepseaBobberEntity.getActiveFor(player);
            if (bobber != null) {
                bobber.onPlayerReelPress();
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
