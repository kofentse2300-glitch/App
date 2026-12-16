package com.manhuntmod.network;

import com.manhuntmod.client.ClientManhuntState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ManhuntStatusPacket(
        int stateOrdinal,
        int difficulty,
        long elapsedTicks,
        int wave,
        int hunterCount,
        boolean hasNearest,
        double nearestX,
        double nearestY,
        double nearestZ,
        double nearestDist,
        String nearestRole
) {
    public static void encode(ManhuntStatusPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.stateOrdinal);
        buf.writeVarInt(p.difficulty);
        buf.writeVarLong(p.elapsedTicks);
        buf.writeVarInt(p.wave);
        buf.writeVarInt(p.hunterCount);
        buf.writeBoolean(p.hasNearest);
        if (p.hasNearest) {
            buf.writeDouble(p.nearestX);
            buf.writeDouble(p.nearestY);
            buf.writeDouble(p.nearestZ);
            buf.writeDouble(p.nearestDist);
            buf.writeUtf(p.nearestRole, 48);
        }
    }

    public static ManhuntStatusPacket decode(FriendlyByteBuf buf) {
        int st = buf.readVarInt();
        int diff = buf.readVarInt();
        long ticks = buf.readVarLong();
        int wave = buf.readVarInt();
        int count = buf.readVarInt();
        boolean has = buf.readBoolean();
        double nx = 0, ny = 0, nz = 0, nd = 0;
        String role = "";
        if (has) {
            nx = buf.readDouble();
            ny = buf.readDouble();
            nz = buf.readDouble();
            nd = buf.readDouble();
            role = buf.readUtf(48);
        }
        return new ManhuntStatusPacket(st, diff, ticks, wave, count, has, nx, ny, nz, nd, role);
    }

    public static void handle(ManhuntStatusPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientManhuntState.update(p)));
        ctx.get().setPacketHandled(true);
    }
}
