package com.wingmod.network;

import com.wingmod.client.FxTracker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: the glider / parkour state of one player. */
public class SyncPacket {
    public final int entityId;
    public final boolean deployed;
    public final boolean gliding;
    public final int parkour;
    public final int dir;
    public final int flapSeq;

    public SyncPacket(int entityId, boolean deployed, boolean gliding, int parkour, int dir, int flapSeq) {
        this.entityId = entityId;
        this.deployed = deployed;
        this.gliding = gliding;
        this.parkour = parkour;
        this.dir = dir;
        this.flapSeq = flapSeq;
    }

    public static void encode(SyncPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.entityId);
        buf.writeBoolean(p.deployed);
        buf.writeBoolean(p.gliding);
        buf.writeByte(p.parkour);
        buf.writeByte(p.dir);
        buf.writeByte(p.flapSeq);
    }

    public static SyncPacket decode(FriendlyByteBuf buf) {
        return new SyncPacket(buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readByte());
    }

    public static void handle(SyncPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FxTracker.onSync(p)));
        c.setPacketHandled(true);
    }
}
