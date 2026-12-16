package com.manhuntmod.network;

import com.manhuntmod.item.MachineGunItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record GunReloadPacket(boolean mainHand) {
    public static void encode(GunReloadPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.mainHand);
    }

    public static GunReloadPacket decode(FriendlyByteBuf buf) {
        return new GunReloadPacket(buf.readBoolean());
    }

    public static void handle(GunReloadPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null && sp.isAlive()) {
                MachineGunItem.tryStartReload(sp, p.mainHand);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
