package com.inkwellforge.network;

import com.inkwellforge.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CSpawnVfxPacket(
        int kindOrdinal,
        double x,
        double y,
        double z,
        double dx,
        double dy,
        int colorHex,
        float scale,
        int durationTicks
) {
    public enum Kind {
        MUZZLE_STAR,
        HIT_POP,
        PARRY_BURST,
        DASH_PUFF,
        EXPLOSION_DOME,
        TELEGRAPH_RING,
        SUPER_BEAM,
        SUPER_AURA,
        SUPER_PHANTOM,
        PHASE_BURST,
        KO_CASCADE
    }

    public static void encode(S2CSpawnVfxPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.kindOrdinal);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeDouble(p.dx);
        buf.writeDouble(p.dy);
        buf.writeInt(p.colorHex);
        buf.writeFloat(p.scale);
        buf.writeVarInt(p.durationTicks);
    }

    public static S2CSpawnVfxPacket decode(FriendlyByteBuf buf) {
        return new S2CSpawnVfxPacket(
                buf.readVarInt(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readInt(),
                buf.readFloat(),
                buf.readVarInt()
        );
    }

    public static void handle(S2CSpawnVfxPacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleVfx(p)));
        ctx.setPacketHandled(true);
    }
}
