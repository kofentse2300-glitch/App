package com.ninjagomod.network;

import com.ninjagomod.ability.AbilityManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SUseAbilityPacket {
    public enum Slot {
        ABILITY_R,
        ABILITY_Z,
        ABILITY_G,
        SPINJITZU_C,
        WEAPON_RMB
    }

    private final Slot slot;

    public C2SUseAbilityPacket(Slot slot) {
        this.slot = slot;
    }

    public static void encode(C2SUseAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.slot);
    }

    public static C2SUseAbilityPacket decode(FriendlyByteBuf buf) {
        return new C2SUseAbilityPacket(buf.readEnum(Slot.class));
    }

    public static void handle(C2SUseAbilityPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            AbilityManager.executeAbility(player, msg.slot);
        }
        ctx.setPacketHandled(true);
    }
}
