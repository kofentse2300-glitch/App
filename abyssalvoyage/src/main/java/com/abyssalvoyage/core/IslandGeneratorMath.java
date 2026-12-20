package com.abyssalvoyage.core;

/**
 * Pure deterministic terrain height and oak tree placement math for Abyssal Voyage's
 * endless deep ocean with exactly one small starter island containing 3 oak trees.
 */
public final class IslandGeneratorMath {
    public static final int MIN_Y = -64;
    public static final int GEN_DEPTH = 384;
    public static final int SEA_LEVEL = 63;
    public static final int OCEAN_FLOOR_BASE_Y = -54;
    public static final double ISLAND_MAX_RADIUS = 16.5;

    public static final int[][] OAK_TREE_ANCHORS = new int[][]{
            {-5, -4},
            {6, -3},
            {0, 6}
    };

    private IslandGeneratorMath() {}

    public static int oceanFloorY(int x, int z) {
        double n1 = Math.sin(x * 0.023 + 0.7) * Math.cos(z * 0.021 - 0.4) * 4.5;
        double n2 = Math.sin((x + z) * 0.047) * 2.2;
        double n3 = Math.cos((x - z * 1.3) * 0.091) * 1.1;
        int raw = (int) Math.round(OCEAN_FLOOR_BASE_Y + n1 + n2 + n3);
        return Math.max(MIN_Y + 4, Math.min(-42, raw));
    }

    public static int surfaceHeightAt(int x, int z) {
        double angle = Math.atan2(z, x);
        double lobe = 1.0
                + 0.14 * Math.sin(angle * 3.0 + 0.6)
                + 0.09 * Math.cos(angle * 5.0 - 0.9);
        double effectiveRadius = 14.0 * lobe;
        double dist = Math.hypot(x, z);

        int floor = oceanFloorY(x, z);
        if (dist > effectiveRadius + 9.0) {
            return floor;
        }
        if (dist <= effectiveRadius) {
            double t = 1.0 - (dist / effectiveRadius);
            double dome = Math.pow(t, 0.72);
            double micro = Math.sin(x * 0.45) * Math.cos(z * 0.45) * 0.45;
            int y = (int) Math.round(SEA_LEVEL + 0.8 + dome * 5.2 + micro);
            return Math.max(SEA_LEVEL, Math.min(SEA_LEVEL + 7, y));
        }
        double shelfT = (dist - effectiveRadius) / 9.0;
        double smooth = shelfT * shelfT * (3.0 - 2.0 * shelfT);
        return (int) Math.round((SEA_LEVEL - 1) * (1.0 - smooth) + floor * smooth);
    }

    public static boolean isOnIsland(int x, int z) {
        return surfaceHeightAt(x, z) >= SEA_LEVEL;
    }

    public static boolean isNearTreeAnchor(int x, int z, int radius) {
        for (int[] anchor : OAK_TREE_ANCHORS) {
            if (Math.abs(x - anchor[0]) <= radius && Math.abs(z - anchor[1]) <= radius) {
                return true;
            }
        }
        return false;
    }

    public static int spawnSurfaceY() {
        return Math.max(SEA_LEVEL + 2, surfaceHeightAt(0, 0) + 1);
    }
}
