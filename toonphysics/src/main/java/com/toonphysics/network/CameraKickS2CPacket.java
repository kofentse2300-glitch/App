package com.toonphysics.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CameraKickS2CPacket(float intensity, int durationTicks, float fovPunch, int flashTicks) {
    public CameraKickS2CPacket(float intensity, int durationTicks) {
        this(intensity, durationTicks, intensity * 12.0F, intensity >= 0.7F ? 3 : 0);
    }

    public static void encode(CameraKickS2CPacket m, FriendlyByteBuf b) {
        b.writeFloat(m.intensity);
        b.writeVarInt(m.durationTicks);
        b.writeFloat(m.fovPunch);
        b.writeVarInt(m.flashTicks);
    }

    public static CameraKickS2CPacket decode(FriendlyByteBuf b) {
        return new CameraKickS2CPacket(b.readFloat(), b.readVarInt(), b.readFloat(), b.readVarInt());
    }

    public static void handle(CameraKickS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.toonphysics.client.ClientPacketHandlers.handleCameraKick(msg)));
        ctx.get().setPacketHandled(true);
    }
}
