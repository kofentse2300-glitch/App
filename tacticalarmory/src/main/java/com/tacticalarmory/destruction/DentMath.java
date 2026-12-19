package com.tacticalarmory.destruction;

public final class DentMath {
    /** Block detaches and collapses once 40% or less of its original integrity remains. */
    public static final float COLLAPSE_REMAINING_THRESHOLD = 0.40F;
    public static final int DENT_STEP_PX = 2;
    public static final int MAX_DENT_PX = 10;

    private DentMath() {}

    public static float computeDentDelta(float weaponDentPower, float blockHardness) {
        if (blockHardness < 0.0F) return 0.0F; // Unbreakable (e.g., bedrock)
        float resistance = Math.max(0.6F, 0.85F + blockHardness * 0.28F);
        float delta = weaponDentPower / resistance;
        return Math.max(0.09F, Math.min(0.45F, delta));
    }

    public static float applyDent(float currentRemaining, float dentDelta) {
        return Math.max(0.0F, Math.min(1.0F, currentRemaining - Math.max(0.0F, dentDelta)));
    }

    public static boolean shouldCollapse(float remainingRatio) {
        return remainingRatio <= COLLAPSE_REMAINING_THRESHOLD + 1e-4F;
    }

    public static float craterScale(float remainingRatio) {
        float damage = Math.max(0.0F, Math.min(1.0F, 1.0F - remainingRatio));
        return 0.24F + damage * 0.56F;
    }

    /** Returns carved crater depth in Minecraft block pixels (16px = 1 block), stepped in exact 2px increments. */
    public static int computeDentDepthPx(float remainingRatio) {
        float damage = Math.max(0.0F, Math.min(1.0F, 1.0F - remainingRatio));
        if (damage <= 0.001F) return 0;
        int steps = Math.max(1, Math.min(MAX_DENT_PX / DENT_STEP_PX, (int) Math.ceil((damage / 0.60F) * (MAX_DENT_PX / (float) DENT_STEP_PX))));
        return steps * DENT_STEP_PX;
    }
}
