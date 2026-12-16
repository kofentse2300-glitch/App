package com.spatialmod.network;

import com.spatialmod.client.ClientFxHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Generic server -> client effect packet. type = Ability ordinal, or SHAKE. */
public class FxPacket {
    public static final int SHAKE = 100;

    public final int type;
    public final int src;
    public final float x, y, z, dx, dy, dz, p1, p2;

    public FxPacket(int type, int src, double x, double y, double z, double dx, double dy, double dz, double p1, double p2) {
        this.type = type;
        this.src = src;
        this.x = (float) x;
        this.y = (float) y;
        this.z = (float) z;
        this.dx = (float) dx;
        this.dy = (float) dy;
        this.dz = (float) dz;
        this.p1 = (float) p1;
        this.p2 = (float) p2;
    }

    public static void encode(FxPacket p, FriendlyByteBuf b) {
        b.writeVarInt(p.type);
        b.writeVarInt(p.src);
        b.writeFloat(p.x);
        b.writeFloat(p.y);
        b.writeFloat(p.z);
        b.writeFloat(p.dx);
        b.writeFloat(p.dy);
        b.writeFloat(p.dz);
        b.writeFloat(p.p1);
        b.writeFloat(p.p2);
    }

    public static FxPacket decode(FriendlyByteBuf b) {
        return new FxPacket(b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(),
                b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat());
    }

    public static void handle(FxPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFxHandler.handle(p)));
        c.setPacketHandled(true);
    }
}
