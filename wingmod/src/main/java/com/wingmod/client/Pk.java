package com.wingmod.client;

/** Parkour constants and shared local-player values. */
public final class Pk {
    public static final int NONE = 0, CLIMB = 1, HANG = 2, SHIMMY = 3, MANTLE = 4, VAULT = 5, LEAP = 6;
    public static final int MANTLE_TICKS = 14, VAULT_TICKS = 9;
    public static final int[] DX = {1, -1, 0, 0};
    public static final int[] DZ = {0, 0, 1, -1};
    public static final float MAX_STAMINA = 100f;

    /** Local player's stamina (client side only). */
    public static float stamina = MAX_STAMINA;

    private Pk() {
    }

    public static boolean isGrip(int s) {
        return s >= CLIMB && s <= VAULT;
    }

    /** Minecraft yaw (degrees) of a player facing the given wall direction index. */
    public static float yawOf(int dir) {
        return (float) Math.toDegrees(Math.atan2(-DX[dir], DZ[dir]));
    }

    public static float smooth(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }
}
