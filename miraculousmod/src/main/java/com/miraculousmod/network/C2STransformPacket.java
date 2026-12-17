package com.miraculousmod.network;

import com.miraculousmod.system.MiraculousManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2STransformPacket() {
    public static void encode(C2STransformPacket msg, FriendlyByteBuf buf) {}
    public static C2STransformPacket decode(FriendlyByteBuf buf) { return new C2STransformPacket(); }

    public static void handle(C2STransformPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) MiraculousManager.toggleTransform(sp, null);
        });
        ctx.get().setPacketHandled(true);
    }
}
