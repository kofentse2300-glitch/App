package com.portalgun.network;

import com.portalgun.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record S2CPortalTeleportPacket(UUID exitPortalId, double x, double y, double z,
                                      float yaw, float pitch, double vx, double vy, double vz) {
    public static void encode(S2CPortalTeleportPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.exitPortalId);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat(msg.yaw);
        buf.writeFloat(msg.pitch);
        buf.writeDouble(msg.vx);
        buf.writeDouble(msg.vy);
        buf.writeDouble(msg.vz);
    }

    public static S2CPortalTeleportPacket decode(FriendlyByteBuf buf) {
        return new S2CPortalTeleportPacket(
            buf.readUUID(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readFloat(), buf.readFloat(),
            buf.readDouble(), buf.readDouble(), buf.readDouble()
        );
    }

    public static void handle(S2CPortalTeleportPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleTeleport(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
