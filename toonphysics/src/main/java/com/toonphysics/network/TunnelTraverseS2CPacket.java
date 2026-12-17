package com.toonphysics.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TunnelTraverseS2CPacket(
        double x, double y, double z,
        double vx, double vy, double vz,
        float yaw, float pitch,
        int pocketModeOrd
) {
    public static void encode(TunnelTraverseS2CPacket m, FriendlyByteBuf b) {
        b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
        b.writeDouble(m.vx); b.writeDouble(m.vy); b.writeDouble(m.vz);
        b.writeFloat(m.yaw); b.writeFloat(m.pitch);
        b.writeVarInt(m.pocketModeOrd);
    }

    public static TunnelTraverseS2CPacket decode(FriendlyByteBuf b) {
        return new TunnelTraverseS2CPacket(
                b.readDouble(), b.readDouble(), b.readDouble(),
                b.readDouble(), b.readDouble(), b.readDouble(),
                b.readFloat(), b.readFloat(), b.readVarInt()
        );
    }

    public static void handle(TunnelTraverseS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.toonphysics.client.ClientPacketHandlers.handleTunnelTraverse(msg)));
        ctx.get().setPacketHandled(true);
    }
}
