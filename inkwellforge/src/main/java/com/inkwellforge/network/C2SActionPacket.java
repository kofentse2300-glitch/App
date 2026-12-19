package com.inkwellforge.network;

import com.inkwellforge.world.ArenaManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record C2SActionPacket(Action action) {
    public enum Action {
        PARRY,
        DOUBLE_JUMP_PARRY,
        DASH,
        EX_SHOT,
        SUPER_ART,
        CYCLE_WEAPON,
        TOGGLE_FIRE,
        FACE_RIGHT,
        FACE_LEFT,
        LEAVE_ARENA
    }

    public static void encode(C2SActionPacket pkt, FriendlyByteBuf buf) {
        buf.writeEnum(pkt.action);
    }

    public static C2SActionPacket decode(FriendlyByteBuf buf) {
        return new C2SActionPacket(buf.readEnum(Action.class));
    }

    public static void handle(C2SActionPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            switch (pkt.action) {
                case PARRY -> ArenaManager.performParry(player);
                case DOUBLE_JUMP_PARRY -> ArenaManager.performDoubleJumpParry(player);
                case DASH -> ArenaManager.performSmokeDash(player);
                case EX_SHOT -> ArenaManager.fireWeapon(player, ArenaManager.getOrCreate(player.getUUID()).weapon, true);
                case SUPER_ART -> ArenaManager.performSuperArt(player);
                case CYCLE_WEAPON -> ArenaManager.cycleWeapon(player);
                case TOGGLE_FIRE -> ArenaManager.toggleAutoFire(player);
                case FACE_RIGHT -> ArenaManager.setFacing(player, true);
                case FACE_LEFT -> ArenaManager.setFacing(player, false);
                case LEAVE_ARENA -> ArenaManager.leaveArena(player, false);
            }
        });
        ctx.setPacketHandled(true);
    }
}
