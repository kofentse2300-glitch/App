package com.grandlinefruits.network;

import com.grandlinefruits.server.AbilityExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ComboAttackPacket() {
    public static void encode(ComboAttackPacket msg, FriendlyByteBuf buf) {}
    public static ComboAttackPacket decode(FriendlyByteBuf buf) { return new ComboAttackPacket(); }

    public static void handle(ComboAttackPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) {
                AbilityExecutor.executeCombo(sp);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
