package com.jujutsukaisen.combat;

/**
 * Pure specification table for the 5-hit fluid Jujutsu martial arts combo chain.
 */
public final class ComboTiming {
    public record StepSpec(
            int stepIndex,
            String animationName,
            int fadeTicks,
            float baseDamage,
            double reach,
            double knockbackHorizontal,
            double knockbackVertical,
            float arcScale,
            int arcTicks,
            boolean isFinisher
    ) {}

    private static final StepSpec[] STEPS = {
            new StepSpec(0, "combo_1_jab",        2,  4.0F, 3.6, 0.35, 0.08, 1.35F,  7, false),
            new StepSpec(1, "combo_2_cross",      2,  5.0F, 3.8, 0.45, 0.10, 1.50F,  8, false),
            new StepSpec(2, "combo_3_spin_kick",  3,  6.5F, 4.2, 0.85, 0.18, 1.95F, 10, false),
            new StepSpec(3, "combo_4_uppercut",   2,  7.5F, 3.9, 0.30, 0.62, 1.75F, 10, false),
            new StepSpec(4, "combo_5_heavy_slam", 3, 11.5F, 4.6, 1.15, -0.58, 2.55F, 13, true)
    };

    public static int getStepCount() {
        return STEPS.length;
    }

    public static StepSpec getStep(int index) {
        int safe = ((index % STEPS.length) + STEPS.length) % STEPS.length;
        return STEPS[safe];
    }

    private ComboTiming() {}
}
