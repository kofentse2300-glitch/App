package com.miraculousmod.network;

import com.miraculousmod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CPlayAnimPacket(int playerId, String animName, boolean priority, int fadeTicks) {
    public static void encode(S2CPlayAnimPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.playerId);
        b.writeUtf(m.animName, 64);
        b.writeBoolean(m.priority);
        b.writeByte(m.fadeTicks);
    }

    public static S2CPlayAnimPacket decode(FriendlyByteBuf b) {
        return new S2CPlayAnimPacket(b.readVarInt(), b.readUtf(64), b.readBoolean(), b.readByte());
    }

    public static void handle(S2CPlayAnimPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
            ClientPacketBridge.playAnim(m.playerId, m.animName, m.priority, m.fadeTicks)));
        ctx.get().setPacketHandled(true);
    }
}
