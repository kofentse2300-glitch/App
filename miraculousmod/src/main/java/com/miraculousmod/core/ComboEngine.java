package com.miraculousmod.core;

/**
 * Pure-Java continuous combo chain & combo cooldown state machine.
 * Players chain 4-hit Right-Click combos, weave R/Z/G skills to keep the combo continuous
 * and trim cooldowns, and enter a crisp combo cooldown after a 4th-hit Finisher or stamina cap.
 */
public final class ComboEngine {
    public static final int STEPS_PER_CHAIN = 4;
    public static final int DECAY_WINDOW_TICKS = 48;       // 2.4s between swings
    public static final int SKILL_DECAY_WINDOW_TICKS = 68; // 3.4s after weaving an ability
    public static final int BASE_COMBO_COOLDOWN_TICKS = 44; // 2.2s finisher recovery
    public static final int MIN_COMBO_COOLDOWN_TICKS = 22;  // 1.1s rewarded by skill weaving
    public static final int MAX_CONTINUOUS_STAMINA = 12;

    private static final int[] STEP_LOCK_TICKS = { 6, 6, 7, 10 };
    private static final float[] STEP_DAMAGE_MULT = { 1.00f, 1.14f, 1.30f, 1.68f };

    public enum Status { EXECUTED, ON_COOLDOWN, SWING_BUSY }

    public record SwingOutcome(Status status, int stepNumber, boolean isFinisher, int chainCount, float damageMultiplier, boolean triggeredCooldown) {
        public static SwingOutcome blocked(Status s, int chain) {
            return new SwingOutcome(s, 0, false, chain, 0f, false);
        }
    }

    private int chainCount;
    private int stepIndex; // 0..3 next step to execute
    private int decayTicks;
    private int decayMaxTicks = DECAY_WINDOW_TICKS;
    private int swingLockTicks;
    private int comboCooldownTicks;
    private int comboCooldownMaxTicks = BASE_COMBO_COOLDOWN_TICKS;
    private int wovenSkills;
    private int staminaUsed;

    public void tick() {
        if (swingLockTicks > 0) swingLockTicks--;
        if (comboCooldownTicks > 0) {
            comboCooldownTicks--;
            if (comboCooldownTicks == 0) {
                staminaUsed = 0;
                wovenSkills = 0;
                // Keep chain alive briefly after combo cooldown finishes so skilled players can stay continuous!
                if (chainCount > 0 && decayTicks < 34) {
                    decayTicks = 34;
                    decayMaxTicks = 34;
                }
            }
        }
        if (decayTicks > 0) {
            decayTicks--;
            if (decayTicks == 0) {
                chainCount = 0;
                stepIndex = 0;
                staminaUsed = 0;
                wovenSkills = 0;
            }
        }
    }

    public SwingOutcome trySwing() {
        if (comboCooldownTicks > 0) {
            return SwingOutcome.blocked(Status.ON_COOLDOWN, chainCount);
        }
        if (swingLockTicks > 0) {
            return SwingOutcome.blocked(Status.SWING_BUSY, chainCount);
        }
        int executedZeroBased = stepIndex;
        int stepNumber = executedZeroBased + 1;
        boolean finisher = (stepNumber == STEPS_PER_CHAIN);

        chainCount++;
        staminaUsed++;
        swingLockTicks = STEP_LOCK_TICKS[executedZeroBased];
        decayTicks = DECAY_WINDOW_TICKS;
        decayMaxTicks = DECAY_WINDOW_TICKS;

        float chainBonus = Math.min(0.60f, (chainCount - 1) * 0.03f);
        float mult = STEP_DAMAGE_MULT[executedZeroBased] * (1.0f + chainBonus);

        boolean triggeredCd = false;
        if (finisher || staminaUsed >= MAX_CONTINUOUS_STAMINA) {
            stepIndex = 0;
            int cd = Math.max(MIN_COMBO_COOLDOWN_TICKS, BASE_COMBO_COOLDOWN_TICKS - wovenSkills * 6);
            comboCooldownTicks = cd;
            comboCooldownMaxTicks = cd;
            // Ensure decay doesn't wipe the combo counter during the mandatory cooldown itself
            decayTicks = Math.max(decayTicks, cd + 32);
            decayMaxTicks = decayTicks;
            triggeredCd = true;
        } else {
            stepIndex = executedZeroBased + 1;
        }
        return new SwingOutcome(Status.EXECUTED, stepNumber, finisher, chainCount, mult, triggeredCd);
    }

    /**
     * Called when the player casts R, Z, or G. Extends the continuous combo chain,
     * lets the player keep climbing ranks, and shaves ticks off an active combo cooldown.
     */
    public void weaveSkill(boolean heavyUltimate) {
        chainCount++;
        wovenSkills = Math.min(4, wovenSkills + 1);
        swingLockTicks = 0;
        decayTicks = Math.max(decayTicks, SKILL_DECAY_WINDOW_TICKS + (heavyUltimate ? 20 : 0));
        decayMaxTicks = decayTicks;
        if (comboCooldownTicks > 0) {
            int shave = heavyUltimate ? 16 : 8;
            comboCooldownTicks = Math.max(0, comboCooldownTicks - shave);
            if (comboCooldownTicks == 0) {
                staminaUsed = Math.max(0, staminaUsed - 4);
            }
        } else {
            // Weaving resets step index from 3 -> 0 so you can loop combos continuously before stamina cap
            if (stepIndex >= STEPS_PER_CHAIN - 1 && staminaUsed < MAX_CONTINUOUS_STAMINA - 2) {
                stepIndex = 0;
            }
        }
    }

    /** Called on a direct Left-Click melee hit to reward aggressive combo uptime. */
    public void registerDirectHit() {
        chainCount++;
        decayTicks = Math.max(decayTicks, DECAY_WINDOW_TICKS);
        decayMaxTicks = Math.max(decayMaxTicks, DECAY_WINDOW_TICKS);
    }

    public void reset() {
        chainCount = 0;
        stepIndex = 0;
        decayTicks = 0;
        decayMaxTicks = DECAY_WINDOW_TICKS;
        swingLockTicks = 0;
        comboCooldownTicks = 0;
        comboCooldownMaxTicks = BASE_COMBO_COOLDOWN_TICKS;
        wovenSkills = 0;
        staminaUsed = 0;
    }

    public int getChainCount() { return chainCount; }
    public int getComboCooldownTicks() { return comboCooldownTicks; }
    public int getDecayTicks() { return decayTicks; }
    public int getNextStep() { return stepIndex + 1; }

    public ComboSnapshot snapshot() {
        return new ComboSnapshot(
            chainCount, stepIndex + 1,
            decayTicks, decayMaxTicks,
            comboCooldownTicks, comboCooldownMaxTicks,
            staminaUsed, MAX_CONTINUOUS_STAMINA,
            computeRank(chainCount)
        );
    }

    public static String computeRank(int hits) {
        if (hits <= 0) return "";
        if (hits <= 2) return "D";
        if (hits <= 5) return "C";
        if (hits <= 9) return "B";
        if (hits <= 14) return "A";
        if (hits <= 21) return "S";
        if (hits <= 31) return "SS";
        return "MIRACULOUS";
    }
}
