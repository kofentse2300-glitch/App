package com.manhuntmod.network;

import com.manhuntmod.item.RiotShieldItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ShieldBashPacket(boolean mainHand) {
    public static void encode(ShieldBashPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.mainHand);
    }

    public static ShieldBashPacket decode(FriendlyByteBuf buf) {
        return new ShieldBashPacket(buf.readBoolean());
    }

    public static void handle(ShieldBashPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null && sp.isAlive()) {
                RiotShieldItem.triggerShockwaveKnockback(sp, p.mainHand);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
