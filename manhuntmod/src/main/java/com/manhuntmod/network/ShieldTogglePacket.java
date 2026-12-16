package com.manhuntmod.network;

import com.manhuntmod.item.RiotShieldItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ShieldTogglePacket() {
    public static void encode(ShieldTogglePacket p, FriendlyByteBuf buf) {}

    public static ShieldTogglePacket decode(FriendlyByteBuf buf) {
        return new ShieldTogglePacket();
    }

    public static void handle(ShieldTogglePacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null && sp.isAlive()) {
                RiotShieldItem.toggleGuard(sp);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
