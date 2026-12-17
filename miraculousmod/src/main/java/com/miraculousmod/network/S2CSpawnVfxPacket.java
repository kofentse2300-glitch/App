package com.miraculousmod.network;

import com.miraculousmod.client.ClientPacketBridge;
import com.miraculousmod.core.VfxType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CSpawnVfxPacket(
    int typeOrdinal,
    double x, double y, double z,
    double dx, double dy, double dz,
    float scale,
    int primaryColor,
    int secondaryColor,
    int durationTicks
) {
    public static void encode(S2CSpawnVfxPacket m, FriendlyByteBuf b) {
        b.writeByte(m.typeOrdinal);
        b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
        b.writeDouble(m.dx); b.writeDouble(m.dy); b.writeDouble(m.dz);
        b.writeFloat(m.scale);
        b.writeInt(m.primaryColor);
        b.writeInt(m.secondaryColor);
        b.writeVarInt(m.durationTicks);
    }

    public static S2CSpawnVfxPacket decode(FriendlyByteBuf b) {
        return new S2CSpawnVfxPacket(
            b.readByte(),
            b.readDouble(), b.readDouble(), b.readDouble(),
            b.readDouble(), b.readDouble(), b.readDouble(),
            b.readFloat(), b.readInt(), b.readInt(), b.readVarInt()
        );
    }

    public static void handle(S2CSpawnVfxPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
            ClientPacketBridge.spawnVfx(VfxType.byOrdinal(m.typeOrdinal),
                m.x, m.y, m.z, m.dx, m.dy, m.dz, m.scale, m.primaryColor, m.secondaryColor, m.durationTicks)));
        ctx.get().setPacketHandled(true);
    }
}
