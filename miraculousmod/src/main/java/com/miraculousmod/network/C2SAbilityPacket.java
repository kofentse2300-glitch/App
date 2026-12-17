package com.miraculousmod.network;

import com.miraculousmod.system.AbilitySystem;
import com.miraculousmod.system.CombatSystem;
import com.miraculousmod.system.MovementSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SAbilityPacket(int action) {
    public static final int SLOT_R = 0;
    public static final int SLOT_Z = 1;
    public static final int SLOT_G = 2;
    public static final int ACTION_COMBO = 3;
    public static final int ACTION_AIR_JUMP = 4;
    public static final int ACTION_HOVER_PULSE = 5;

    public static void encode(C2SAbilityPacket msg, FriendlyByteBuf buf) { buf.writeByte(msg.action); }
    public static C2SAbilityPacket decode(FriendlyByteBuf buf) { return new C2SAbilityPacket(buf.readByte()); }

    public static void handle(C2SAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            switch (msg.action) {
                case SLOT_R, SLOT_Z, SLOT_G -> AbilitySystem.triggerAbility(sp, msg.action);
                case ACTION_COMBO -> CombatSystem.performComboSwing(sp, null);
                case ACTION_AIR_JUMP -> MovementSystem.tryAirOrWallJump(sp);
                case ACTION_HOVER_PULSE -> MovementSystem.pulseHover(sp);
                default -> {}
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
