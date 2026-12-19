package com.valentinemod.network;

import com.valentinemod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CSpawnVfxPacket {
    private final double x, y, z;
    private final int vfxType, variant;

    public S2CSpawnVfxPacket(double x, double y, double z, int vfxType, int variant) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.vfxType = vfxType;
        this.variant = variant;
    }

    public static void encode(S2CSpawnVfxPacket pkt, FriendlyByteBuf buf) {
        buf.writeDouble(pkt.x);
        buf.writeDouble(pkt.y);
        buf.writeDouble(pkt.z);
        buf.writeVarInt(pkt.vfxType);
        buf.writeVarInt(pkt.variant);
    }

    public static S2CSpawnVfxPacket decode(FriendlyByteBuf buf) {
        return new S2CSpawnVfxPacket(buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CSpawnVfxPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketBridge.spawnVfx(pkt.x, pkt.y, pkt.z, pkt.vfxType, pkt.variant)));
        ctx.setPacketHandled(true);
    }
}
