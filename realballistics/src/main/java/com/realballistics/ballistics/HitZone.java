package com.realballistics.ballistics;

public enum HitZone {
    HEAD("HEAD", 2.35f),
    CHEST("CHEST", 1.15f),
    LEFT_ARM("LEFT ARM", 0.72f),
    RIGHT_ARM("RIGHT ARM", 0.72f),
    LEFT_LEG("LEFT LEG", 0.78f),
    RIGHT_LEG("RIGHT LEG", 0.78f);

    public final String label;
    public final float damageMultiplier;

    HitZone(String label, float damageMultiplier) {
        this.label = label;
        this.damageMultiplier = damageMultiplier;
    }

    public boolean isLeg() {
        return this == LEFT_LEG || this == RIGHT_LEG;
    }

    public boolean isArm() {
        return this == LEFT_ARM || this == RIGHT_ARM;
    }
}
