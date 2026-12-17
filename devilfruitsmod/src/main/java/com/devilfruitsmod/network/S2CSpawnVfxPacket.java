package com.devilfruitsmod.network;

import com.devilfruitsmod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CSpawnVfxPacket(
        int typeOrdinal,
        int ownerId,
        double ox, double oy, double oz,
        double tx, double ty, double tz,
        float scale,
        int durationTicks,
        int colorA,
        int colorB,
        int flags
) {
    public static final int FLAG_HAKI = 1;
    public static final int FLAG_RIGHT_HAND = 1 << 1;
    public static final int FLAG_LEFT_HAND = 1 << 2;
    public static final int FLAG_FLAME = 1 << 3;
    public static final int FLAG_NIKA = 1 << 4;
    public static final int FLAG_KICK = 1 << 5;
    public static final int FLAG_LIGHTNING = 1 << 6;
    public static final int FLAG_SNAKE = 1 << 7;

    public static void encode(S2CSpawnVfxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.typeOrdinal);
        buf.writeVarInt(msg.ownerId);
        buf.writeDouble(msg.ox);
        buf.writeDouble(msg.oy);
        buf.writeDouble(msg.oz);
        buf.writeDouble(msg.tx);
        buf.writeDouble(msg.ty);
        buf.writeDouble(msg.tz);
        buf.writeFloat(msg.scale);
        buf.writeVarInt(msg.durationTicks);
        buf.writeInt(msg.colorA);
        buf.writeInt(msg.colorB);
        buf.writeVarInt(msg.flags);
    }

    public static S2CSpawnVfxPacket decode(FriendlyByteBuf buf) {
        return new S2CSpawnVfxPacket(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readVarInt()
        );
    }

    public static void handle(S2CSpawnVfxPacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketBridge.onSpawnVfx(msg)));
        ctx.setPacketHandled(true);
    }
}
