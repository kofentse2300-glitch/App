package com.yonkofruits.network;

import com.yonkofruits.server.AbilityExecutor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TriggerAbilityPacket(int slot) {
    public static void encode(TriggerAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slot);
    }

    public static TriggerAbilityPacket decode(FriendlyByteBuf buf) {
        return new TriggerAbilityPacket(buf.readVarInt());
    }

    public static void handle(TriggerAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                AbilityExecutor.executeAbility(player, msg.slot);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
