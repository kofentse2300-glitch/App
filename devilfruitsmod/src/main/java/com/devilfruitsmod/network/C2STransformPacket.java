package com.devilfruitsmod.network;

import com.devilfruitsmod.system.DevilFruitManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2STransformPacket(boolean revertToBase) {
    public static void encode(C2STransformPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.revertToBase);
    }

    public static C2STransformPacket decode(FriendlyByteBuf buf) {
        return new C2STransformPacket(buf.readBoolean());
    }

    public static void handle(C2STransformPacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sp = ctx.getSender();
            if (sp != null && sp.isAlive()) {
                DevilFruitManager.tryCycleTransform(sp, msg.revertToBase);
            }
        });
        ctx.setPacketHandled(true);
    }
}
