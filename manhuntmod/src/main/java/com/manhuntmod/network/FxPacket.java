package com.manhuntmod.network;

import com.manhuntmod.client.ClientFxHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record FxPacket(int kind, int entityId, double x, double y, double z, double dx, double dy, double dz) {
    public static final int GUN_RECOIL = 0;
    public static final int BULLET_BLAST = 1;
    public static final int SHIELD_SHOCKWAVE = 2;
    public static final int ROOF_COLLAPSE = 3;
    public static final int BLOCK_CARVE = 4;

    public static void encode(FxPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.kind);
        buf.writeVarInt(p.entityId);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeDouble(p.dx);
        buf.writeDouble(p.dy);
        buf.writeDouble(p.dz);
    }

    public static FxPacket decode(FriendlyByteBuf buf) {
        return new FxPacket(
                buf.readVarInt(), buf.readVarInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(FxPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFxHandler.handle(p)));
        ctx.get().setPacketHandled(true);
    }
}
