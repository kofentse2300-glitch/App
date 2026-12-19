package com.realballistics.network;

import com.realballistics.client.TracerRenderer;
import com.realballistics.item.GunType;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MuzzleFxPacket {
    public final Vec3 start;
    public final Vec3 end;
    public final GunType gunType;
    public final boolean hitEntity;
    public final boolean hitBlock;
    public final String hitZoneLabel;
    public final Direction face;

    public MuzzleFxPacket(Vec3 start, Vec3 end, GunType gunType, boolean hitEntity,
                          boolean hitBlock, String hitZoneLabel, Direction face) {
        this.start = start;
        this.end = end;
        this.gunType = gunType;
        this.hitEntity = hitEntity;
        this.hitBlock = hitBlock;
        this.hitZoneLabel = hitZoneLabel;
        this.face = face;
    }

    public static void encode(MuzzleFxPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.start.x);
        buf.writeDouble(msg.start.y);
        buf.writeDouble(msg.start.z);
        buf.writeDouble(msg.end.x);
        buf.writeDouble(msg.end.y);
        buf.writeDouble(msg.end.z);
        buf.writeEnum(msg.gunType);
        buf.writeBoolean(msg.hitEntity);
        buf.writeBoolean(msg.hitBlock);
        buf.writeUtf(msg.hitZoneLabel);
        buf.writeByte(msg.face.get3DDataValue());
    }

    public static MuzzleFxPacket decode(FriendlyByteBuf buf) {
        Vec3 s = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Vec3 e = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        GunType t = buf.readEnum(GunType.class);
        boolean he = buf.readBoolean();
        boolean hb = buf.readBoolean();
        String label = buf.readUtf(32);
        Direction f = Direction.from3DDataValue(buf.readByte());
        return new MuzzleFxPacket(s, e, t, he, hb, label, f);
    }

    public static void handle(MuzzleFxPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> TracerRenderer.onMuzzleFx(msg)));
        ctx.setPacketHandled(true);
    }
}
