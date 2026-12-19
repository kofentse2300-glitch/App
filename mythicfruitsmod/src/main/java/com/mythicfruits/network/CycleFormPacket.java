package com.mythicfruits.network;

import com.mythicfruits.ability.AbilityExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CycleFormPacket {
    private final int delta; // +1 next, -1 prev, 0 toggle aura

    public CycleFormPacket(int delta) { this.delta = delta; }
    public static void encode(CycleFormPacket msg, FriendlyByteBuf buf) { buf.writeInt(msg.delta); }
    public static CycleFormPacket decode(FriendlyByteBuf buf) { return new CycleFormPacket(buf.readInt()); }

    public static void handle(CycleFormPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (msg.delta == 0) AbilityExecutor.toggleAura(player);
            else AbilityExecutor.cycleForm(player, msg.delta);
        });
        ctx.get().setPacketHandled(true);
    }
}
