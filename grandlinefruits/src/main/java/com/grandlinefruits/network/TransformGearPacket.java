package com.grandlinefruits.network;

import com.grandlinefruits.server.AbilityExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TransformGearPacket(boolean resetToBase) {
    public static void encode(TransformGearPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.resetToBase);
    }

    public static TransformGearPacket decode(FriendlyByteBuf buf) {
        return new TransformGearPacket(buf.readBoolean());
    }

    public static void handle(TransformGearPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) {
                AbilityExecutor.transformGear(sp, msg.resetToBase);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
