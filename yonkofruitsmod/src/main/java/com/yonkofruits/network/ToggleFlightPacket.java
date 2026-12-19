package com.yonkofruits.network;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.server.FormHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ToggleFlightPacket() {
    public static void encode(ToggleFlightPacket msg, FriendlyByteBuf buf) {}

    public static ToggleFlightPacket decode(FriendlyByteBuf buf) {
        return new ToggleFlightPacket();
    }

    public static void handle(ToggleFlightPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap ->
                        FormHandler.toggleFlight(player, cap.state()));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
