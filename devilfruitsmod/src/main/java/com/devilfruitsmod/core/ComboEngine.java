package com.devilfruitsmod.core;

/**
 * Pure left-click M1 combo engine.
 * Enforces an exact 0.30-second (6 ticks at 20 TPS) cooldown between combo hits
 * and provides 4 unique strikes per form (24 unique hits total).
 */
public final class ComboEngine {
    public static final int COMBO_COOLDOWN_TICKS = 6;     // 0.30 seconds exact
    public static final int COMBO_RESET_WINDOW_TICKS = 30; // 1.50 seconds before chain resets to hit 1
    public static final int MAX_COMBO_STEPS = 4;

    public record ComboHit(
            int step,
            String animName,
            float damage,
            double reach,
            double arcRadius,
            double knockback,
            boolean isKick,
            boolean isFinisher,
            boolean rightSide
    ) {}

    public static boolean canSwing(long currentTick, long lastComboTick) {
        if (lastComboTick < 0) return true;
        return (currentTick - lastComboTick) >= COMBO_COOLDOWN_TICKS;
    }

    public static int nextStep(long currentTick, long lastComboTick, int currentStep) {
        if (lastComboTick < 0 || (currentTick - lastComboTick) > COMBO_RESET_WINDOW_TICKS) {
            return 1;
        }
        return (currentStep % MAX_COMBO_STEPS) + 1;
    }

    public static ComboHit getHit(GearForm form, int step) {
        int s = Math.max(1, Math.min(MAX_COMBO_STEPS, step));
        boolean fin = (s == 4);
        String prefix = switch (form) {
            case BASE -> "combo_base_";
            case GEAR_2 -> "combo_g2_";
            case GEAR_3 -> "combo_g3_";
            case GEAR_4_BOUNCE -> "combo_b4_";
            case GEAR_4_SNAKE -> "combo_s4_";
            case GEAR_5 -> "combo_g5_";
        };
        float baseDmg = switch (form) {
            case BASE -> 4.5f;
            case GEAR_2 -> 6.5f;
            case GEAR_3 -> 10.5f;
            case GEAR_4_BOUNCE -> 12.0f;
            case GEAR_4_SNAKE -> 11.0f;
            case GEAR_5 -> 15.0f;
        };
        double baseReach = switch (form) {
            case BASE -> 5.2;
            case GEAR_2 -> 6.4;
            case GEAR_3 -> 7.0;
            case GEAR_4_BOUNCE -> 7.5;
            case GEAR_4_SNAKE -> 8.8;
            case GEAR_5 -> 8.4;
        };
        double arc = switch (form) {
            case GEAR_3, GEAR_4_BOUNCE -> 2.8;
            case GEAR_5 -> 3.2;
            default -> 2.2;
        };
        float dmgMult = switch (s) {
            case 1 -> 0.90f;
            case 2 -> 1.00f;
            case 3 -> 1.15f;
            default -> 1.48f;
        };
        double kb = switch (s) {
            case 1 -> 0.35;
            case 2 -> 0.42;
            case 3 -> 0.58;
            default -> 1.18;
        };
        boolean isKick = switch (form) {
            case BASE, GEAR_2, GEAR_4_BOUNCE -> s == 3;
            case GEAR_5 -> s == 2 || s == 3;
            default -> false;
        };
        boolean rightSide = (s == 1 || s == 3 || s == 4);
        return new ComboHit(s, prefix + s, baseDmg * dmgMult, baseReach + (fin ? 1.2 : 0.0), arc + (fin ? 0.6 : 0.0), kb, isKick, fin, rightSide);
    }

    private ComboEngine() {}
}
