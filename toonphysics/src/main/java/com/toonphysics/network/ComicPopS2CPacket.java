package com.toonphysics.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Sends a 3D comic word-pop, oriented shockwave ring, or smear arc to tracking clients. */
public record ComicPopS2CPacket(
        byte kind, // 0 = word, 1 = ring, 2 = smear
        double x, double y, double z,
        float a, float b, float c, // ring normal (nx,ny,nz) OR word (scale,0,0) OR smear (yawDeg,radius,horizFlag)
        int value, // wordId OR argb
        float extra, // ring maxRadius
        int life
) {
    public static ComicPopS2CPacket word(double x, double y, double z, int wordId, float scale) {
        return new ComicPopS2CPacket((byte) 0, x, y, z, scale, 0, 0, wordId, 0, 20);
    }

    public static ComicPopS2CPacket ring(double x, double y, double z, float nx, float ny, float nz,
                                         float maxRadius, int argb, int life) {
        return new ComicPopS2CPacket((byte) 1, x, y, z, nx, ny, nz, argb, maxRadius, life);
    }

    public static ComicPopS2CPacket smear(double x, double y, double z, float yawDeg, float radius,
                                          boolean horizontal, int argb, int life) {
        return new ComicPopS2CPacket((byte) 2, x, y, z, yawDeg, radius, horizontal ? 1.0F : 0.0F, argb, 0, life);
    }

    public static void encode(ComicPopS2CPacket m, FriendlyByteBuf buf) {
        buf.writeByte(m.kind);
        buf.writeDouble(m.x); buf.writeDouble(m.y); buf.writeDouble(m.z);
        buf.writeFloat(m.a); buf.writeFloat(m.b); buf.writeFloat(m.c);
        buf.writeInt(m.value);
        buf.writeFloat(m.extra);
        buf.writeVarInt(m.life);
    }

    public static ComicPopS2CPacket decode(FriendlyByteBuf buf) {
        return new ComicPopS2CPacket(
                buf.readByte(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readInt(),
                buf.readFloat(),
                buf.readVarInt()
        );
    }

    public static void handle(ComicPopS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.toonphysics.client.ClientPacketHandlers.handleComicPop(msg)));
        ctx.get().setPacketHandled(true);
    }
}
