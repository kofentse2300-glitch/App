package com.realballistics.network;

import com.realballistics.item.GunItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ToggleAdsPacket {
    private final boolean toggleFireMode;

    public ToggleAdsPacket(boolean toggleFireMode) {
        this.toggleFireMode = toggleFireMode;
    }

    public static void encode(ToggleAdsPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.toggleFireMode);
    }

    public static ToggleAdsPacket decode(FriendlyByteBuf buf) {
        return new ToggleAdsPacket(buf.readBoolean());
    }

    public static void handle(ToggleAdsPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            if (msg.toggleFireMode) {
                ItemStack stack = player.getMainHandItem();
                if (stack.getItem() instanceof GunItem gunItem) {
                    gunItem.toggleFireMode(stack, player);
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
