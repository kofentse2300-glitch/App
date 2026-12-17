package com.devilfruitsmod.network;

import com.devilfruitsmod.system.DevilFruitManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SSkyBouncePacket() {
    public static void encode(C2SSkyBouncePacket msg, FriendlyByteBuf buf) {}

    public static C2SSkyBouncePacket decode(FriendlyByteBuf buf) {
        return new C2SSkyBouncePacket();
    }

    public static void handle(C2SSkyBouncePacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sp = ctx.getSender();
            if (sp != null && sp.isAlive()) {
                DevilFruitManager.trySkyBounce(sp);
            }
        });
        ctx.setPacketHandled(true);
    }
}
