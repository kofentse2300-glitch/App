package com.portalgun.network;

import com.portalgun.core.PortalPhysics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record C2SPortalCrossPacket(UUID portalId, double vx, double vy, double vz) {
    public static void encode(C2SPortalCrossPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.portalId);
        buf.writeDouble(msg.vx);
        buf.writeDouble(msg.vy);
        buf.writeDouble(msg.vz);
    }

    public static C2SPortalCrossPacket decode(FriendlyByteBuf buf) {
        return new C2SPortalCrossPacket(buf.readUUID(), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(C2SPortalCrossPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isAlive()) return;
            PortalPhysics.handleClientCrossing(player, msg.portalId, new Vec3(msg.vx, msg.vy, msg.vz));
        });
        ctx.get().setPacketHandled(true);
    }
}
