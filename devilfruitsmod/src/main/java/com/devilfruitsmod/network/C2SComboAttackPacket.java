package com.devilfruitsmod.network;

import com.devilfruitsmod.system.DevilFruitManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SComboAttackPacket() {
    public static void encode(C2SComboAttackPacket msg, FriendlyByteBuf buf) {}

    public static C2SComboAttackPacket decode(FriendlyByteBuf buf) {
        return new C2SComboAttackPacket();
    }

    public static void handle(C2SComboAttackPacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sp = ctx.getSender();
            if (sp != null && sp.isAlive() && sp.getMainHandItem().isEmpty()) {
                DevilFruitManager.tryComboAttack(sp);
            }
        });
        ctx.setPacketHandled(true);
    }
}
