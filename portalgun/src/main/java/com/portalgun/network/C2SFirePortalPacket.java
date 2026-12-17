package com.portalgun.network;

import com.portalgun.core.PortalColor;
import com.portalgun.item.PortalGunItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SFirePortalPacket(PortalColor color) {
    public static void encode(C2SFirePortalPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.color.id);
    }

    public static C2SFirePortalPacket decode(FriendlyByteBuf buf) {
        return new C2SFirePortalPacket(PortalColor.byId(buf.readByte()));
    }

    public static void handle(C2SFirePortalPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isAlive()) return;
            ItemStack stack = PortalGunItem.getHeldStack(player);
            if (!stack.isEmpty()) {
                PortalGunItem.firePortal(player, stack, msg.color);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
