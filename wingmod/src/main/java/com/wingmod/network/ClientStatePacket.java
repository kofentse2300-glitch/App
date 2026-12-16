package com.wingmod.network;

import com.wingmod.common.ServerState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: what the local player is doing right now (gliding, parkour state, flap counter). */
public class ClientStatePacket {
    public final boolean gliding;
    public final int parkour;
    public final int dir;
    public final int flapSeq;

    public ClientStatePacket(boolean gliding, int parkour, int dir, int flapSeq) {
        this.gliding = gliding;
        this.parkour = parkour;
        this.dir = dir;
        this.flapSeq = flapSeq;
    }

    public static void encode(ClientStatePacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.gliding);
        buf.writeByte(p.parkour);
        buf.writeByte(p.dir);
        buf.writeByte(p.flapSeq);
    }

    public static ClientStatePacket decode(FriendlyByteBuf buf) {
        return new ClientStatePacket(buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readByte());
    }

    public static void handle(ClientStatePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sp = c.getSender();
            if (sp == null) return;
            ServerState.Data d = ServerState.get(sp);
            d.gliding = p.gliding && d.deployed;
            d.parkour = Math.max(0, Math.min(6, p.parkour));
            d.dir = Math.max(0, Math.min(3, p.dir));
            d.flapSeq = p.flapSeq & 0x7F;
            if (d.gliding || d.parkour != 0) d.protect = 30;
            ServerState.broadcast(sp);
        });
        c.setPacketHandled(true);
    }
}
