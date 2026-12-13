package com.webslinger.network;

import com.webslinger.SuitUtil;
import com.webslinger.server.SwingTracker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: "I started/changed/stopped swinging from this anchor". */
public record SwingPacket(boolean active, double x, double y, double z) {
    public static final double MAX_RANGE = 80.0;

    public static void encode(SwingPacket m, FriendlyByteBuf b) {
        b.writeBoolean(m.active);
        b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
    }

    public static SwingPacket decode(FriendlyByteBuf b) {
        return new SwingPacket(b.readBoolean(), b.readDouble(), b.readDouble(), b.readDouble());
    }

    public static void handle(SwingPacket m, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        ServerPlayer p = c.getSender();
        if (p != null) {
            if (!m.active) {
                SwingTracker.stop(p, 40);
            } else if (Double.isFinite(m.x) && Double.isFinite(m.y) && Double.isFinite(m.z)
                    && SuitUtil.canSling(p)
                    && p.getEyePosition().distanceToSqr(m.x, m.y, m.z) <= MAX_RANGE * MAX_RANGE) {
                SwingTracker.start(p, new Vec3(m.x, m.y, m.z));
            }
        }
        c.setPacketHandled(true);
    }
}
