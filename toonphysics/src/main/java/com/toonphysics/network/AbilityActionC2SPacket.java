package com.toonphysics.network;

import com.toonphysics.core.CartoonPhysicsManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record AbilityActionC2SPacket(int action, float param) {
    public static final int TOGGLE_MALLET = 0; // R
    public static final int RUG_PULL = 1;      // G
    public static final int RUG_RESTORE = 2;   // Shift+G
    public static final int Z_ABILITY = 3;     // Z (Super Boing / Air-Stomp / Shift+Z squish)
    public static final int COYOTE_START = 4;  // Client-predicted ledge walk-off

    public AbilityActionC2SPacket(int action) {
        this(action, 0.0F);
    }

    public static void encode(AbilityActionC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.action);
        buf.writeFloat(msg.param);
    }

    public static AbilityActionC2SPacket decode(FriendlyByteBuf buf) {
        return new AbilityActionC2SPacket(buf.readVarInt(), buf.readFloat());
    }

    public static void handle(AbilityActionC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !sp.isAlive()) return;
            switch (msg.action) {
                case TOGGLE_MALLET -> CartoonPhysicsManager.togglePocketMallet(sp);
                case RUG_PULL -> CartoonPhysicsManager.triggerRugPullAbility(sp, false);
                case RUG_RESTORE -> CartoonPhysicsManager.triggerRugPullAbility(sp, true);
                case Z_ABILITY -> CartoonPhysicsManager.triggerZAbility(sp);
                case COYOTE_START -> CartoonPhysicsManager.requestClientCoyoteHang(sp);
                default -> {}
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
