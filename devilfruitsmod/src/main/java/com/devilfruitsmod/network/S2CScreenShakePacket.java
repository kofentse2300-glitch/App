package com.devilfruitsmod.network;

import com.devilfruitsmod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CScreenShakePacket(float intensity, int ticks, int impactFlashTicks, int flashColor) {
    public static void encode(S2CScreenShakePacket msg, FriendlyByteBuf buf) {
        buf.writeFloat(msg.intensity);
        buf.writeVarInt(msg.ticks);
        buf.writeVarInt(msg.impactFlashTicks);
        buf.writeInt(msg.flashColor);
    }

    public static S2CScreenShakePacket decode(FriendlyByteBuf buf) {
        return new S2CScreenShakePacket(buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readInt());
    }

    public static void handle(S2CScreenShakePacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketBridge.onScreenShake(msg)));
        ctx.setPacketHandled(true);
    }
}
