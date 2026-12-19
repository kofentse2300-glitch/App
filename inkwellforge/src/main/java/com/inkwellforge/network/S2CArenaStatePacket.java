package com.inkwellforge.network;

import com.inkwellforge.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CArenaStatePacket(
        boolean inArena,
        String bossId,
        float bossHealth,
        float bossMaxHealth,
        int bossPhase,
        int meterCharge,
        int weaponOrdinal,
        int superArtOrdinal,
        boolean invulnerable,
        boolean autoFire,
        boolean facingRight,
        int verticalAim,
        int playerHp,
        int playerMaxHp,
        int parryCount,
        int superCardsUsed,
        boolean victoryActive,
        int victoryTicksLeft,
        String victoryGrade,
        boolean defeatActive,
        int arenaTimerTicks,
        float playerX
) {
    public static void encode(S2CArenaStatePacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.inArena);
        buf.writeUtf(p.bossId);
        buf.writeFloat(p.bossHealth);
        buf.writeFloat(p.bossMaxHealth);
        buf.writeVarInt(p.bossPhase);
        buf.writeVarInt(p.meterCharge);
        buf.writeVarInt(p.weaponOrdinal);
        buf.writeVarInt(p.superArtOrdinal);
        buf.writeBoolean(p.invulnerable);
        buf.writeBoolean(p.autoFire);
        buf.writeBoolean(p.facingRight);
        buf.writeVarInt(p.verticalAim);
        buf.writeVarInt(p.playerHp);
        buf.writeVarInt(p.playerMaxHp);
        buf.writeVarInt(p.parryCount);
        buf.writeVarInt(p.superCardsUsed);
        buf.writeBoolean(p.victoryActive);
        buf.writeVarInt(p.victoryTicksLeft);
        buf.writeUtf(p.victoryGrade);
        buf.writeBoolean(p.defeatActive);
        buf.writeVarInt(p.arenaTimerTicks);
        buf.writeFloat(p.playerX);
    }

    public static S2CArenaStatePacket decode(FriendlyByteBuf buf) {
        return new S2CArenaStatePacket(
                buf.readBoolean(),
                buf.readUtf(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readUtf(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readFloat()
        );
    }

    public static void handle(S2CArenaStatePacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleArenaState(p)));
        ctx.setPacketHandled(true);
    }
}
