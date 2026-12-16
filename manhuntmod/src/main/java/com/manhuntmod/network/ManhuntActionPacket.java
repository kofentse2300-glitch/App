package com.manhuntmod.network;

import com.manhuntmod.manhunt.ManhuntManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ManhuntActionPacket(int action, int extra) {
    public static final int START = 0;
    public static final int PAUSE = 1;
    public static final int RESUME = 2;
    public static final int END = 3;
    public static final int GIVE_KIT = 4;
    public static final int SET_DIFFICULTY = 5;

    public static void encode(ManhuntActionPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.action);
        buf.writeVarInt(p.extra);
    }

    public static ManhuntActionPacket decode(FriendlyByteBuf buf) {
        return new ManhuntActionPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ManhuntActionPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            switch (p.action) {
                case START -> ManhuntManager.start(sp);
                case PAUSE -> ManhuntManager.pause(sp);
                case RESUME -> ManhuntManager.resume(sp);
                case END -> ManhuntManager.end(sp);
                case GIVE_KIT -> ManhuntManager.giveKit(sp);
                case SET_DIFFICULTY -> ManhuntManager.setDifficulty(sp, p.extra);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
