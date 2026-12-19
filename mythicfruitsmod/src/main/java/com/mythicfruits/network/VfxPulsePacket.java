package com.mythicfruits.network;

import com.mythicfruits.client.VfxClientHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class VfxPulsePacket {
    private final double x, y, z;
    private final String kind;
    private final int color;
    private final float radius;
    private final float shake;
    private final String banner;

    public VfxPulsePacket(double x, double y, double z, String kind, int color, float radius, float shake, String banner) {
        this.x = x; this.y = y; this.z = z;
        this.kind = kind; this.color = color;
        this.radius = radius; this.shake = shake;
        this.banner = banner == null ? "" : banner;
    }

    public static void encode(VfxPulsePacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x); buf.writeDouble(msg.y); buf.writeDouble(msg.z);
        buf.writeUtf(msg.kind); buf.writeInt(msg.color);
        buf.writeFloat(msg.radius); buf.writeFloat(msg.shake);
        buf.writeUtf(msg.banner);
    }

    public static VfxPulsePacket decode(FriendlyByteBuf buf) {
        return new VfxPulsePacket(buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readUtf(), buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readUtf());
    }

    public static void handle(VfxPulsePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                VfxClientHandler.handlePulse(msg.x, msg.y, msg.z, msg.kind, msg.color, msg.radius, msg.shake, msg.banner)));
        ctx.get().setPacketHandled(true);
    }
}
