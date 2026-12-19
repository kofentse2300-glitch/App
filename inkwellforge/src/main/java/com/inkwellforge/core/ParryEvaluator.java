package com.inkwellforge.core;

public final class ParryEvaluator {
    public static final double PARRY_RADIUS = 2.65;
    public static final double PARRY_BOUNCE_Y = 0.68;
    public static final int PARRY_HITSTOP_TICKS = 4;

    private ParryEvaluator() {}

    public static boolean canParry(boolean isPinkParryable, boolean alreadyParried, double distanceSq) {
        return isPinkParryable && !alreadyParried && distanceSq <= PARRY_RADIUS * PARRY_RADIUS;
    }

    public static float[] computeSpreadAngles(int pellets, float halfConeDegrees) {
        if (pellets <= 1) return new float[]{0.0f};
        float[] angles = new float[pellets];
        float step = (halfConeDegrees * 2.0f) / (pellets - 1);
        for (int i = 0; i < pellets; i++) {
            angles[i] = -halfConeDegrees + step * i;
        }
        return angles;
    }
}
