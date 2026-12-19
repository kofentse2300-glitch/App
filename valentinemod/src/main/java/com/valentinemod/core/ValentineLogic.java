package com.valentinemod.core;

/**
 * Pure, side-effect-free gameplay math for Amour & Roses so rules are unit-testable
 * without booting Minecraft.
 */
public final class ValentineLogic {
    private ValentineLogic() {}

    /** Returns true when all 4 Cupid Seraph Armor slots are worn. */
    public static boolean isFullSeraphSet(int wornSeraphPieces) {
        return wornSeraphPieces >= 4;
    }

    /**
     * Computes clamped gentle falling vertical velocity for Cupid's Seraph Armor gliding.
     * Preserves upward jumps and caps downward fall speed when airborne with the full set.
     */
    public static double computeSeraphGlideVy(double currentVy, boolean sneaking, boolean inSanctuary) {
        if (currentVy >= 0.0) {
            return currentVy;
        }
        double maxFall = sneaking ? -0.10 : (inSanctuary ? -0.14 : -0.18);
        return Math.max(currentVy, maxFall);
    }

    /** Scales fall damage based on worn Seraph pieces (4 pieces = 80% reduction). */
    public static float computeSeraphFallDamage(float rawDamage, int wornSeraphPieces) {
        if (rawDamage <= 0.0f) return 0.0f;
        int clamped = Math.max(0, Math.min(4, wornSeraphPieces));
        float reduction = clamped >= 4 ? 0.80f : clamped * 0.15f;
        return Math.max(0.0f, rawDamage * (1.0f - reduction));
    }

    /**
     * Advances the Rose Rapier 3-step combo index (0 -> 1 -> 2 -> 0).
     * Resets to 0 if more than {@link ValentineConstants#RAPIER_COMBO_WINDOW_TICKS} passed.
     */
    public static int nextRapierComboStep(int currentStep, int ticksSinceLastHit) {
        if (ticksSinceLastHit > ValentineConstants.RAPIER_COMBO_WINDOW_TICKS || ticksSinceLastHit < 0) {
            return 0;
        }
        return (Math.max(0, currentStep) + 1) % 3;
    }

    /** Maps a rapier combo step to its bonus damage multiplier. */
    public static float rapierComboMultiplier(int step) {
        return switch (Math.floorMod(step, 3)) {
            case 1 -> 1.15f;
            case 2 -> 1.35f;
            default -> 1.0f;
        };
    }

    /** Lifesteal healed by a Rose Rapier hit (scaled by combo step and Sanctuary aura). */
    public static float computeRapierLifesteal(float damageDealt, int comboStep, boolean inSanctuary) {
        if (damageDealt <= 0.0f) return 0.0f;
        float ratio = (Math.floorMod(comboStep, 3) == 2 ? 0.22f : 0.12f) + (inSanctuary ? 0.05f : 0.0f);
        float healed = damageDealt * ratio;
        return Math.min(4.0f, Math.max(0.5f, healed));
    }

    /** Maps combo step to PlayerAnimator animation key. */
    public static String rapierAnimForStep(int step) {
        return switch (Math.floorMod(step, 3)) {
            case 1 -> ValentineConstants.ANIM_RAPIER_SLASH_2;
            case 2 -> ValentineConstants.ANIM_RAPIER_FLOURISH;
            default -> ValentineConstants.ANIM_RAPIER_SLASH_1;
        };
    }

    /** Computes Cupid's Bow arrow power [0..1] from draw duration using vanilla-like curve. */
    public static float cupidBowPower(int chargeTicks) {
        if (chargeTicks <= 0) return 0.0f;
        float f = chargeTicks / 18.0f;
        f = (f * f + f * 2.0f) / 3.0f;
        return Math.min(1.0f, f);
    }

    /** Computes Heart Arrow damage given draw power and whether shooter is in Rosepetal Sanctuary. */
    public static double cupidArrowDamage(float power, boolean inSanctuary) {
        float p = Math.max(0.0f, Math.min(1.0f, power));
        double base = 2.5 + p * 5.5;
        return inSanctuary ? base * 1.2 : base;
    }

    /** Computes Heart Arrow healing amount for friendly players/pets. */
    public static float cupidArrowHeal(float power) {
        float p = Math.max(0.0f, Math.min(1.0f, power));
        return 2.0f + p * 4.0f;
    }

    /** Computes Charm effect duration in ticks given hit power and distance falloff. */
    public static int charmDurationTicks(float power, double distance) {
        float p = Math.max(0.1f, Math.min(1.0f, power));
        double distFactor = Math.max(0.5, 1.0 - Math.max(0.0, distance) / 40.0);
        return (int) Math.round((80 + p * 100) * distFactor);
    }

    /** Computes AoE healing falloff for the Enchanted Rose Bouquet. */
    public static float bouquetHealAmount(double distance, double radius, boolean inSanctuary) {
        if (radius <= 0.0 || distance > radius) return 0.0f;
        double falloff = 1.0 - 0.45 * (Math.max(0.0, distance) / radius);
        float base = (float) (5.0 * falloff);
        return inSanctuary ? base * 1.25f : base;
    }

    /** Simple cooldown check returning remaining ticks (0 when ready). */
    public static int remainingCooldown(long lastUseTick, long nowTick, int cooldownTicks) {
        long elapsed = nowTick - lastUseTick;
        if (elapsed >= cooldownTicks || elapsed < 0) return 0;
        return (int) (cooldownTicks - elapsed);
    }
}
