package com.portalgun.client;

import com.portalgun.network.S2CPortalGunAnimPacket;

import java.util.UUID;

/**
 * Pure primitive/UUID client animation & prediction state holder.
 * Intentionally references ZERO net.minecraft.client.* types so PortalGunItem
 * can inspect it behind FMLEnvironment.dist == Dist.CLIENT safely on servers.
 */
public final class ClientPortalState {
    private static volatile int currentGunAnim = S2CPortalGunAnimPacket.ANIM_IDLE;
    private static volatile long gunAnimExpireMs = 0L;
    private static volatile boolean gunAnimRestart = false;

    private static volatile UUID lastPredictedExitId = null;
    private static volatile long lastPredictedExitMs = 0L;

    private ClientPortalState() {}

    public static void triggerGunAnim(int animId) {
        long durationMs = (animId == S2CPortalGunAnimPacket.ANIM_RELOAD) ? 900L : 460L;
        currentGunAnim = animId;
        gunAnimExpireMs = System.currentTimeMillis() + durationMs;
        gunAnimRestart = true;
    }

    public static int getCurrentGunAnim() {
        if (currentGunAnim != S2CPortalGunAnimPacket.ANIM_IDLE
            && System.currentTimeMillis() > gunAnimExpireMs) {
            currentGunAnim = S2CPortalGunAnimPacket.ANIM_IDLE;
        }
        return currentGunAnim;
    }

    public static boolean consumeGunAnimRestart() {
        if (gunAnimRestart) {
            gunAnimRestart = false;
            return true;
        }
        return false;
    }

    public static void recordPredictedTeleport(UUID exitPortalId) {
        lastPredictedExitId = exitPortalId;
        lastPredictedExitMs = System.currentTimeMillis();
    }

    public static boolean wasRecentlyPredicted(UUID exitPortalId) {
        return exitPortalId.equals(lastPredictedExitId)
            && (System.currentTimeMillis() - lastPredictedExitMs) < 350L;
    }

    public static void reset() {
        currentGunAnim = S2CPortalGunAnimPacket.ANIM_IDLE;
        gunAnimExpireMs = 0L;
        gunAnimRestart = false;
        lastPredictedExitId = null;
        lastPredictedExitMs = 0L;
    }
}
