package com.portalgun.network;

import com.portalgun.item.PortalGunItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SReloadPortalsPacket() {
    public static void encode(C2SReloadPortalsPacket msg, FriendlyByteBuf buf) {}

    public static C2SReloadPortalsPacket decode(FriendlyByteBuf buf) {
        return new C2SReloadPortalsPacket();
    }

    public static void handle(C2SReloadPortalsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isAlive()) return;
            ItemStack stack = PortalGunItem.getHeldStack(player);
            if (!stack.isEmpty()) {
                PortalGunItem.reloadPortals(player, stack);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
