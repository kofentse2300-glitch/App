package com.grandlinefruits.network;

import com.grandlinefruits.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record PlayPlayerAnimPacket(UUID playerUuid, String animName, String gearFormId) {
    public static void encode(PlayPlayerAnimPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerUuid);
        buf.writeUtf(msg.animName);
        buf.writeUtf(msg.gearFormId);
    }

    public static PlayPlayerAnimPacket decode(FriendlyByteBuf buf) {
        return new PlayPlayerAnimPacket(buf.readUUID(), buf.readUtf(), buf.readUtf());
    }

    public static void handle(PlayPlayerAnimPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.handleRemoteAnim(msg)));
        ctx.get().setPacketHandled(true);
    }
}
