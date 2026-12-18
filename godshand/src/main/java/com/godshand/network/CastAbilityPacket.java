package com.godshand.network;

import com.godshand.ability.AbilityManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CastAbilityPacket {
    public static final int ABILITY_ASTEROID = 0;
    public static final int ABILITY_BLOOD_VORTEX = 1;

    private final int abilityId;

    public CastAbilityPacket(int abilityId) {
        this.abilityId = abilityId;
    }

    public static void encode(CastAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.abilityId);
    }

    public static CastAbilityPacket decode(FriendlyByteBuf buf) {
        return new CastAbilityPacket(buf.readVarInt());
    }

    public static void handle(CastAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                AbilityManager.handleCast(player, msg.abilityId);
            }
        });
        context.setPacketHandled(true);
    }
}
