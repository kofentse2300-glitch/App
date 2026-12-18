package com.godshand.client;

import com.godshand.client.fx.ImpactFrameOverlay;
import com.godshand.client.fx.WorldFxManager;
import com.godshand.network.AsteroidFxPacket;
import com.godshand.network.BloodVortexPacket;
import net.minecraft.client.Minecraft;

public final class ClientPacketHandler {
    private ClientPacketHandler() {}

    public static void handleCooldown(int abilityId, int ticks) {
        ClientState.setCooldown(abilityId, ticks);
    }

    public static void handleAsteroid(AsteroidFxPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (msg.isImpactPhase) {
            WorldFxManager.spawnAsteroidImpact(msg.targetX, msg.targetY, msg.targetZ, msg.seed);
            ImpactFrameOverlay.trigger(ImpactFrameOverlay.THEME_GOLD, 18.0f, 1.85f);
        } else {
            WorldFxManager.spawnAsteroidBeacon(msg.targetX, msg.targetY, msg.targetZ, msg.seed);
            if (msg.playCutscene && mc.player != null && mc.player.getId() == msg.casterId) {
                ClientState.startAsteroidCutscene(msg.seed);
            }
        }
    }

    public static void handleBloodVortex(BloodVortexPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (msg.isDetonation) {
            WorldFxManager.spawnBloodDetonation(msg.centerX, msg.centerY, msg.centerZ, msg.seed);
            ImpactFrameOverlay.trigger(ImpactFrameOverlay.THEME_CRIMSON, 16.0f, 1.55f);
        } else {
            WorldFxManager.spawnBloodVortex(msg.casterId, msg.centerX, msg.centerY, msg.centerZ,
                    msg.entityIds, msg.seed);
            if (mc.player != null && mc.player.getId() == msg.casterId) {
                ClientState.startBloodAnim();
            }
        }
    }
}
