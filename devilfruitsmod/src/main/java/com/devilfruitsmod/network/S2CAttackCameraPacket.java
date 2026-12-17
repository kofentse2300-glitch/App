package com.devilfruitsmod.network;

import com.devilfruitsmod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CAttackCameraPacket(int styleOrdinal, int durationTicks, float baseYaw, float basePitch) {
    public static void encode(S2CAttackCameraPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.styleOrdinal);
        buf.writeVarInt(msg.durationTicks);
        buf.writeFloat(msg.baseYaw);
        buf.writeFloat(msg.basePitch);
    }

    public static S2CAttackCameraPacket decode(FriendlyByteBuf buf) {
        return new S2CAttackCameraPacket(buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(S2CAttackCameraPacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketBridge.onAttackCamera(msg)));
        ctx.setPacketHandled(true);
    }
}
