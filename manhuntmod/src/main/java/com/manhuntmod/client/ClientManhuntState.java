package com.manhuntmod.client;

import com.manhuntmod.network.ManhuntStatusPacket;

public class ClientManhuntState {
    public static int stateOrdinal = 0; // 0=IDLE, 1=ACTIVE, 2=PAUSED
    public static int difficulty = 1;
    public static long elapsedTicks = 0;
    public static int wave = 1;
    public static int hunterCount = 0;

    public static boolean hasNearest = false;
    public static double nearestX = 0;
    public static double nearestY = 0;
    public static double nearestZ = 0;
    public static double nearestDist = 0;
    public static String nearestRole = "";

    // Visual juice timers (client-only)
    public static float recoilAmount = 0F;
    public static int muzzleFlashTicks = 0;
    public static float screenShake = 0F;

    public static void update(ManhuntStatusPacket p) {
        stateOrdinal = p.stateOrdinal();
        difficulty = p.difficulty();
        elapsedTicks = p.elapsedTicks();
        wave = p.wave();
        hunterCount = p.hunterCount();
        hasNearest = p.hasNearest();
        nearestX = p.nearestX();
        nearestY = p.nearestY();
        nearestZ = p.nearestZ();
        nearestDist = p.nearestDist();
        nearestRole = p.nearestRole();
    }

    public static void tickClient() {
        if (recoilAmount > 0F) recoilAmount = Math.max(0F, recoilAmount * 0.62F - 0.02F);
        if (muzzleFlashTicks > 0) muzzleFlashTicks--;
        if (screenShake > 0F) screenShake = Math.max(0F, screenShake * 0.78F - 0.03F);
    }
}
