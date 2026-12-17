package com.miraculousmod.network;

import com.miraculousmod.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CScreenShakePacket(float intensity, int durationTicks, int flashColor) {
    public static void encode(S2CScreenShakePacket m, FriendlyByteBuf b) {
        b.writeFloat(m.intensity);
        b.writeByte(m.durationTicks);
        b.writeInt(m.flashColor);
    }

    public static S2CScreenShakePacket decode(FriendlyByteBuf b) {
        return new S2CScreenShakePacket(b.readFloat(), b.readByte(), b.readInt());
    }

    public static void handle(S2CScreenShakePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
            ClientState.triggerShake(m.intensity, m.durationTicks, m.flashColor)));
        ctx.get().setPacketHandled(true);
    }
}
