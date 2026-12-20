package com.abyssalvoyage.network;

import com.abyssalvoyage.client.anim.AbyssalVoyagePlayerAnimations;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record PlayerAnimSyncPacket(UUID playerId, String animName) {
    public static void encode(PlayerAnimSyncPacket p, FriendlyByteBuf buf) {
        buf.writeUUID(p.playerId);
        buf.writeUtf(p.animName, 48);
    }

    public static PlayerAnimSyncPacket decode(FriendlyByteBuf buf) {
        return new PlayerAnimSyncPacket(buf.readUUID(), buf.readUtf(48));
    }

    public static void handle(PlayerAnimSyncPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        AbyssalVoyagePlayerAnimations.playRemote(pkt.playerId, pkt.animName)));
        ctx.get().setPacketHandled(true);
    }
}
