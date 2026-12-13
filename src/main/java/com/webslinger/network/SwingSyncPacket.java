package com.webslinger.network;

import com.webslinger.client.ClientSwingData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> clients tracking the player: draw (or stop drawing) this player's web line. */
public record SwingSyncPacket(int entityId, boolean active, double x, double y, double z) {
    public static void encode(SwingSyncPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.entityId);
        b.writeBoolean(m.active);
        b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z);
    }

    public static SwingSyncPacket decode(FriendlyByteBuf b) {
        return new SwingSyncPacket(b.readVarInt(), b.readBoolean(), b.readDouble(), b.readDouble(), b.readDouble());
    }

    public static void handle(SwingSyncPacket m, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSwingData.onSync(m));
        c.setPacketHandled(true);
    }
}
