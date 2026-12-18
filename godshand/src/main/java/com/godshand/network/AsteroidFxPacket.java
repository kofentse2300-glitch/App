package com.godshand.network;

import com.godshand.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AsteroidFxPacket {
    public final int casterId;
    public final double targetX;
    public final double targetY;
    public final double targetZ;
    public final long seed;
    public final boolean playCutscene;
    public final boolean isImpactPhase;

    public AsteroidFxPacket(int casterId, double targetX, double targetY, double targetZ,
                            long seed, boolean playCutscene, boolean isImpactPhase) {
        this.casterId = casterId;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
        this.seed = seed;
        this.playCutscene = playCutscene;
        this.isImpactPhase = isImpactPhase;
    }

    public static void encode(AsteroidFxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.casterId);
        buf.writeDouble(msg.targetX);
        buf.writeDouble(msg.targetY);
        buf.writeDouble(msg.targetZ);
        buf.writeLong(msg.seed);
        buf.writeBoolean(msg.playCutscene);
        buf.writeBoolean(msg.isImpactPhase);
    }

    public static AsteroidFxPacket decode(FriendlyByteBuf buf) {
        return new AsteroidFxPacket(
                buf.readVarInt(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readLong(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    public static void handle(AsteroidFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandler.handleAsteroid(msg)));
        context.setPacketHandled(true);
    }
}
