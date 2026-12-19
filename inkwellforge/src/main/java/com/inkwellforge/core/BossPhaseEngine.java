package com.inkwellforge.core;

public final class BossPhaseEngine {
    public static final int TRANSITION_TICKS = 36;

    private final BossType bossType;
    private int phase = 1;
    private int transitionTimer = 0;
    private int attackCooldown = 40;
    private int attackIndex = 0;
    private boolean defeated = false;

    public BossPhaseEngine(BossType bossType) {
        this.bossType = bossType;
    }

    public int evaluatePhaseForHealth(float currentHealth, float maxHealth) {
        if (maxHealth <= 0.0f) return 3;
        float ratio = Math.max(0.0f, Math.min(1.0f, currentHealth / maxHealth));
        if (ratio <= bossType.getPhase3Threshold()) {
            return 3;
        }
        if (ratio <= bossType.getPhase2Threshold()) {
            return 2;
        }
        return 1;
    }

    public boolean updateHealth(float currentHealth, float maxHealth) {
        if (currentHealth <= 0.0f) {
            defeated = true;
            return false;
        }
        int target = evaluatePhaseForHealth(currentHealth, maxHealth);
        if (target > phase) {
            phase = target;
            transitionTimer = TRANSITION_TICKS;
            attackCooldown = TRANSITION_TICKS + 14;
            attackIndex = 0;
            return true;
        }
        return false;
    }

    public void tick() {
        if (transitionTimer > 0) transitionTimer--;
        if (attackCooldown > 0) attackCooldown--;
    }

    public boolean isTransitioning() { return transitionTimer > 0; }
    public boolean isReadyToAttack() { return !defeated && transitionTimer <= 0 && attackCooldown <= 0; }

    public int consumeNextAttack() {
        int current = attackIndex % 3;
        attackIndex++;
        int baseCd = switch (phase) {
            case 1 -> 58;
            case 2 -> 42;
            default -> 30;
        };
        attackCooldown = baseCd;
        return current;
    }

    public float getSpeedMultiplier() {
        return switch (phase) {
            case 1 -> 1.0f;
            case 2 -> 1.32f;
            default -> 1.65f;
        };
    }

    public int getPhase() { return phase; }
    public int getTransitionTimer() { return transitionTimer; }
    public int getAttackCooldown() { return attackCooldown; }
    public boolean isDefeated() { return defeated; }

    public void forcePhase(int targetPhase) {
        int clamped = Math.max(1, Math.min(3, targetPhase));
        if (clamped != phase) {
            phase = clamped;
            transitionTimer = TRANSITION_TICKS;
            attackCooldown = TRANSITION_TICKS + 10;
            attackIndex = 0;
        }
    }
}
