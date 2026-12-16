package com.manhuntmod.network;

import com.manhuntmod.item.MachineGunItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record GunFirePacket(boolean mainHand) {
    public static void encode(GunFirePacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.mainHand);
    }

    public static GunFirePacket decode(FriendlyByteBuf buf) {
        return new GunFirePacket(buf.readBoolean());
    }

    public static void handle(GunFirePacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null && sp.isAlive()) {
                MachineGunItem.tryFireServer(sp, p.mainHand);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
