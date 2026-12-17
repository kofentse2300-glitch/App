package com.devilfruitsmod.network;

import com.devilfruitsmod.core.AbilitySlot;
import com.devilfruitsmod.system.DevilFruitManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SAbilityPacket(int slotOrdinal, boolean sneaking) {
    public static void encode(C2SAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slotOrdinal);
        buf.writeBoolean(msg.sneaking);
    }

    public static C2SAbilityPacket decode(FriendlyByteBuf buf) {
        return new C2SAbilityPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(C2SAbilityPacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sp = ctx.getSender();
            if (sp != null && sp.isAlive()) {
                DevilFruitManager.tryUseAbility(sp, AbilitySlot.byOrdinal(msg.slotOrdinal), msg.sneaking || sp.isShiftKeyDown());
            }
        });
        ctx.setPacketHandled(true);
    }
}
