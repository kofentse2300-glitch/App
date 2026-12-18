package com.godshand.network;

import com.godshand.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class BloodVortexPacket {
    public final int casterId;
    public final double centerX;
    public final double centerY;
    public final double centerZ;
    public final int[] entityIds;
    public final boolean isDetonation;
    public final long seed;

    public BloodVortexPacket(int casterId, double centerX, double centerY, double centerZ,
                             int[] entityIds, boolean isDetonation, long seed) {
        this.casterId = casterId;
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
        this.entityIds = entityIds;
        this.isDetonation = isDetonation;
        this.seed = seed;
    }

    public static void encode(BloodVortexPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.casterId);
        buf.writeDouble(msg.centerX);
        buf.writeDouble(msg.centerY);
        buf.writeDouble(msg.centerZ);
        buf.writeVarInt(msg.entityIds.length);
        for (int id : msg.entityIds) {
            buf.writeVarInt(id);
        }
        buf.writeBoolean(msg.isDetonation);
        buf.writeLong(msg.seed);
    }

    public static BloodVortexPacket decode(FriendlyByteBuf buf) {
        int casterId = buf.readVarInt();
        double cx = buf.readDouble();
        double cy = buf.readDouble();
        double cz = buf.readDouble();
        int len = buf.readVarInt();
        int[] ids = new int[len];
        for (int i = 0; i < len; i++) {
            ids[i] = buf.readVarInt();
        }
        boolean det = buf.readBoolean();
        long seed = buf.readLong();
        return new BloodVortexPacket(casterId, cx, cy, cz, ids, det, seed);
    }

    public static void handle(BloodVortexPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandler.handleBloodVortex(msg)));
        context.setPacketHandled(true);
    }
}
