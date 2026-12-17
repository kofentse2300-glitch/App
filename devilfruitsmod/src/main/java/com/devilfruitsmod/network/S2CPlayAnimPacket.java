package com.devilfruitsmod.network;

import com.devilfruitsmod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CPlayAnimPacket(int entityId, String animName, int fadeTicks) {
    public static void encode(S2CPlayAnimPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.animName, 64);
        buf.writeVarInt(msg.fadeTicks);
    }

    public static S2CPlayAnimPacket decode(FriendlyByteBuf buf) {
        return new S2CPlayAnimPacket(buf.readVarInt(), buf.readUtf(64), buf.readVarInt());
    }

    public static void handle(S2CPlayAnimPacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketBridge.onPlayAnim(msg)));
        ctx.setPacketHandled(true);
    }
}
