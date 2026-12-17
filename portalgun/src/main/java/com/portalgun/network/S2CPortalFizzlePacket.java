package com.portalgun.network;

import com.portalgun.client.ClientPacketHandlers;
import com.portalgun.core.PortalColor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CPortalFizzlePacket(double x, double y, double z,
                                    double nx, double ny, double nz,
                                    PortalColor color, boolean collapse) {
    public S2CPortalFizzlePacket(Vec3 pos, Vec3 normal, PortalColor color, boolean collapse) {
        this(pos.x, pos.y, pos.z, normal.x, normal.y, normal.z, color, collapse);
    }

    public static void encode(S2CPortalFizzlePacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat((float) msg.nx);
        buf.writeFloat((float) msg.ny);
        buf.writeFloat((float) msg.nz);
        buf.writeByte(msg.color.id);
        buf.writeBoolean(msg.collapse);
    }

    public static S2CPortalFizzlePacket decode(FriendlyByteBuf buf) {
        return new S2CPortalFizzlePacket(
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readFloat(), buf.readFloat(), buf.readFloat(),
            PortalColor.byId(buf.readByte()), buf.readBoolean()
        );
    }

    public static void handle(S2CPortalFizzlePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleFizzle(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
