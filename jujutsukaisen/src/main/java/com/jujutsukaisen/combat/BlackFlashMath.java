package com.jujutsukaisen.combat;

/**
 * Pure combat geometry & Black Flash timing math (decoupled for JUnit 5 testing).
 */
public final class BlackFlashMath {
    public static final float BLACK_FLASH_DAMAGE_MULTIPLIER = 2.5F;
    public static final float BLACK_FLASH_CE_RESTORE = 140.0F;
    public static final int BLACK_FLASH_COOLDOWN_TICKS = 60;
    public static final int TIMING_WINDOW_MIN_REMAINING = 6;
    public static final int TIMING_WINDOW_MAX_REMAINING = 14;
    public static final double DEFAULT_MIN_HIT_DOT = 0.25;

    /**
     * Checks if a target relative vector falls inside the forward melee cone.
     */
    public static boolean isInHitCone(double lookX, double lookY, double lookZ,
                                      double relX, double relY, double relZ,
                                      double maxReach, double minDot) {
        double distSqr = relX * relX + relY * relY + relZ * relZ;
        if (distSqr < 1.0E-6) {
            return true;
        }
        if (distSqr > maxReach * maxReach) {
            return false;
        }
        double lookLen = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        if (lookLen < 1.0E-6) {
            return false;
        }
        double dist = Math.sqrt(distSqr);
        double dot = (lookX * relX + lookY * relY + lookZ * relZ) / (lookLen * dist);
        return dot >= minDot;
    }

    /**
     * True when the player lands a strike right inside the precision combo timing window.
     */
    public static boolean isPrecisionTiming(int remainingComboWindowTicks) {
        return remainingComboWindowTicks >= TIMING_WINDOW_MIN_REMAINING
                && remainingComboWindowTicks <= TIMING_WINDOW_MAX_REMAINING;
    }

    /**
     * Decides whether a landed hit becomes a Black Flash.
     */
    public static boolean shouldTriggerBlackFlash(boolean ceReinforced,
                                                  boolean isFinisher,
                                                  int remainingComboWindowTicks,
                                                  int blackFlashCooldownTicks,
                                                  double roll01) {
        if (blackFlashCooldownTicks > 0) {
            return false;
        }
        boolean inSweetSpot = isPrecisionTiming(remainingComboWindowTicks);
        if (ceReinforced && inSweetSpot) {
            return roll01 < 0.35;
        }
        if (ceReinforced && isFinisher) {
            return roll01 < 0.22;
        }
        if (isFinisher) {
            return roll01 < 0.12;
        }
        return false;
    }

    public static float computeHitDamage(float baseDamage, boolean ceReinforced, boolean blackFlash) {
        float dmg = ceReinforced ? baseDamage * 1.38F : baseDamage;
        if (blackFlash) {
            dmg *= BLACK_FLASH_DAMAGE_MULTIPLIER;
        }
        return dmg;
    }

    private BlackFlashMath() {}
}
