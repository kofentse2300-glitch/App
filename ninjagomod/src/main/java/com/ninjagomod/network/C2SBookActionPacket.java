package com.ninjagomod.network;

import com.ninjagomod.ability.BookActionHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SBookActionPacket {
    public enum Action {
        SELECT_ELEMENT,
        UNLOCK_SKILL,
        TOGGLE_FOUR_ARMS,
        MERGE_WEAPONS,
        SPLIT_MEGA_WEAPON,
        TRAVEL_DIMENSION,
        SUMMON_WU
    }

    private final Action action;
    private final String payload;

    public C2SBookActionPacket(Action action, String payload) {
        this.action = action;
        this.payload = payload == null ? "" : payload;
    }

    public static void encode(C2SBookActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.payload, 128);
    }

    public static C2SBookActionPacket decode(FriendlyByteBuf buf) {
        return new C2SBookActionPacket(buf.readEnum(Action.class), buf.readUtf(128));
    }

    public static void handle(C2SBookActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            BookActionHandler.handle(player, msg.action, msg.payload);
        }
        ctx.setPacketHandled(true);
    }
}
