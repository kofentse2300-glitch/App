package com.miraculousmod.core;

public record ComboSnapshot(
    int chainCount,
    int nextStep,
    int decayTicks,
    int decayMaxTicks,
    int comboCooldownTicks,
    int comboCooldownMaxTicks,
    int staminaUsed,
    int staminaMax,
    String rank
) {
    public boolean isOnComboCooldown() {
        return comboCooldownTicks > 0;
    }

    public float decayFraction() {
        return decayMaxTicks <= 0 ? 0f : Math.max(0f, Math.min(1f, (float) decayTicks / decayMaxTicks));
    }

    public float cooldownFraction() {
        return comboCooldownMaxTicks <= 0 ? 0f : Math.max(0f, Math.min(1f, (float) comboCooldownTicks / comboCooldownMaxTicks));
    }
}
