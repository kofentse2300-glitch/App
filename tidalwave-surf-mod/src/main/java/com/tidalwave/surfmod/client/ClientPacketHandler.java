package com.tidalwave.surfmod.client;

import com.tidalwave.surfmod.entity.AbstractSurfboardEntity;
import com.tidalwave.surfmod.network.SurfStateSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

/** Client-only half of {@link SurfStateSyncPacket}; kept out of the packet class so servers never load it. */
public final class ClientPacketHandler {

    public static void handleSurfState(SurfStateSyncPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Entity rider = mc.level.getEntity(msg.riderEntityId());
        AbstractSurfboardEntity.SurfAnimState[] states = AbstractSurfboardEntity.SurfAnimState.values();
        AbstractSurfboardEntity.SurfAnimState state = states[Math.max(0, Math.min(msg.animStateOrdinal(), states.length - 1))];

        if (rider instanceof AbstractClientPlayer clientPlayer) {
            SurfPlayerAnimator.applyAnimState(clientPlayer, state);
            if (mc.player != null && mc.player.getId() == clientPlayer.getId()) {
                SurfHudOverlay.updateTelemetry(state, msg.inBarrel(), msg.trickScore(), msg.speedMetersPerSec());
            }
        }
    }

    private ClientPacketHandler() {}
}
