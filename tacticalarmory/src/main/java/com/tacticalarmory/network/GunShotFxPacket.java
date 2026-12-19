package com.tacticalarmory.network;

import com.tacticalarmory.client.ClientEvents;
import com.tacticalarmory.gun.GunSpec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class GunShotFxPacket {
    public final int shooterId;
    public final int specOrdinal;
    public final Vec3 start;
    public final Vec3 end;
    public final boolean hitEntity;
    public final int hitZoneOrdinal;

    public GunShotFxPacket(int shooterId, int specOrdinal, Vec3 start, Vec3 end, boolean hitEntity, int hitZoneOrdinal) {
        this.shooterId = shooterId;
        this.specOrdinal = specOrdinal;
        this.start = start;
        this.end = end;
        this.hitEntity = hitEntity;
        this.hitZoneOrdinal = hitZoneOrdinal;
    }

    public static void encode(GunShotFxPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.shooterId);
        buf.writeVarInt(msg.specOrdinal);
        buf.writeDouble(msg.start.x);
        buf.writeDouble(msg.start.y);
        buf.writeDouble(msg.start.z);
        buf.writeDouble(msg.end.x);
        buf.writeDouble(msg.end.y);
        buf.writeDouble(msg.end.z);
        buf.writeBoolean(msg.hitEntity);
        buf.writeByte(msg.hitZoneOrdinal);
    }

    public static GunShotFxPacket decode(FriendlyByteBuf buf) {
        return new GunShotFxPacket(
                buf.readVarInt(),
                buf.readVarInt(),
                new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                buf.readBoolean(),
                buf.readByte()
        );
    }

    public static void handle(GunShotFxPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            GunSpec[] specs = GunSpec.values();
            GunSpec spec = (msg.specOrdinal >= 0 && msg.specOrdinal < specs.length) ? specs[msg.specOrdinal] : GunSpec.M4A1;
            ClientEvents.onShotFx(msg.shooterId, spec, msg.start, msg.end, msg.hitEntity, msg.hitZoneOrdinal);
        }));
        ctx.setPacketHandled(true);
    }
}
