package com.miraculousmod.network;

import com.miraculousmod.client.ClientState;
import com.miraculousmod.core.ComboSnapshot;
import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CSyncStatePacket(
    int playerId,
    int activeOrdinal,
    int stanceIndex,
    int cdR, int maxR,
    int cdZ, int maxZ,
    int cdG, int maxG,
    int chainCount, int nextStep,
    int decayTicks, int decayMax,
    int comboCd, int comboCdMax,
    int staminaUsed, int staminaMax,
    int armedFlags,
    int hoverTicks,
    boolean isSelf
) {
    public static S2CSyncStatePacket from(int playerId, PlayerMiraculousState st, boolean isSelf) {
        ComboSnapshot snap = st.getCombo().snapshot();
        return new S2CSyncStatePacket(
            playerId,
            st.getActiveType() == null ? -1 : st.getActiveType().ordinal(),
            st.getDragonStance().getIndex(),
            st.getCooldowns().getRemaining(0), st.getCooldowns().getMax(0),
            st.getCooldowns().getRemaining(1), st.getCooldowns().getMax(1),
            st.getCooldowns().getRemaining(2), st.getCooldowns().getMax(2),
            snap.chainCount(), snap.nextStep(),
            snap.decayTicks(), snap.decayMaxTicks(),
            snap.comboCooldownTicks(), snap.comboCooldownMaxTicks(),
            snap.staminaUsed(), snap.staminaMax(),
            st.getArmedFlags(),
            st.getHoverTicksRemaining(),
            isSelf
        );
    }

    public static void encode(S2CSyncStatePacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.playerId);
        b.writeByte(m.activeOrdinal);
        b.writeByte(m.stanceIndex);
        b.writeVarInt(m.cdR); b.writeVarInt(m.maxR);
        b.writeVarInt(m.cdZ); b.writeVarInt(m.maxZ);
        b.writeVarInt(m.cdG); b.writeVarInt(m.maxG);
        b.writeVarInt(m.chainCount); b.writeByte(m.nextStep);
        b.writeVarInt(m.decayTicks); b.writeVarInt(m.decayMax);
        b.writeVarInt(m.comboCd); b.writeVarInt(m.comboCdMax);
        b.writeByte(m.staminaUsed); b.writeByte(m.staminaMax);
        b.writeVarInt(m.armedFlags);
        b.writeVarInt(m.hoverTicks);
        b.writeBoolean(m.isSelf);
    }

    public static S2CSyncStatePacket decode(FriendlyByteBuf b) {
        return new S2CSyncStatePacket(
            b.readVarInt(), b.readByte(), b.readByte(),
            b.readVarInt(), b.readVarInt(),
            b.readVarInt(), b.readVarInt(),
            b.readVarInt(), b.readVarInt(),
            b.readVarInt(), b.readByte(),
            b.readVarInt(), b.readVarInt(),
            b.readVarInt(), b.readVarInt(),
            b.readByte(), b.readByte(),
            b.readVarInt(), b.readVarInt(), b.readBoolean()
        );
    }

    public static void handle(S2CSyncStatePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            MiraculousType type = MiraculousType.byOrdinal(m.activeOrdinal);
            ClientState.setRemoteActive(m.playerId, type, m.armedFlags);
            if (m.isSelf) {
                ClientState.updateLocal(type, DragonStance.byIndex(m.stanceIndex),
                    m.cdR, m.maxR, m.cdZ, m.maxZ, m.cdG, m.maxG,
                    m.chainCount, m.nextStep, m.decayTicks, m.decayMax,
                    m.comboCd, m.comboCdMax, m.staminaUsed, m.staminaMax,
                    m.armedFlags, m.hoverTicks);
            }
        }));
        ctx.get().setPacketHandled(true);
    }
}
