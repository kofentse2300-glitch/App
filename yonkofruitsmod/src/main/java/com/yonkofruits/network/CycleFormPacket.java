package com.yonkofruits.network;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.core.FruitCatalog;
import com.yonkofruits.server.FormHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CycleFormPacket(boolean resetToBase) {
    public static void encode(CycleFormPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.resetToBase);
    }

    public static CycleFormPacket decode(FriendlyByteBuf buf) {
        return new CycleFormPacket(buf.readBoolean());
    }

    public static void handle(CycleFormPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                    int next = FruitCatalog.nextFormIndex(cap.state().getFruit(), cap.state().getFormIndex(), msg.resetToBase);
                    FormHandler.setForm(player, cap.state(), next);
                });
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
