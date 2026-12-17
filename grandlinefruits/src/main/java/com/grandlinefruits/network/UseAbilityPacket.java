package com.grandlinefruits.network;

import com.grandlinefruits.ability.AbilitySlot;
import com.grandlinefruits.server.AbilityExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UseAbilityPacket(int slotOrdinal, boolean shiftHeld) {
    public static void encode(UseAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.slotOrdinal);
        buf.writeBoolean(msg.shiftHeld);
    }

    public static UseAbilityPacket decode(FriendlyByteBuf buf) {
        return new UseAbilityPacket(buf.readInt(), buf.readBoolean());
    }

    public static void handle(UseAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) {
                AbilitySlot[] vals = AbilitySlot.values();
                if (msg.slotOrdinal >= 0 && msg.slotOrdinal < vals.length) {
                    AbilityExecutor.executeAbility(sp, vals[msg.slotOrdinal], msg.shiftHeld);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
