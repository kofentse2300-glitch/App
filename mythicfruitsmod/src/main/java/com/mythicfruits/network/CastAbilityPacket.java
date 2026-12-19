package com.mythicfruits.network;

import com.mythicfruits.ability.AbilityExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CastAbilityPacket {
    private final int slot;

    public CastAbilityPacket(int slot) { this.slot = slot; }
    public static void encode(CastAbilityPacket msg, FriendlyByteBuf buf) { buf.writeInt(msg.slot); }
    public static CastAbilityPacket decode(FriendlyByteBuf buf) { return new CastAbilityPacket(buf.readInt()); }

    public static void handle(CastAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) AbilityExecutor.execute(player, msg.slot);
        });
        ctx.get().setPacketHandled(true);
    }
}
