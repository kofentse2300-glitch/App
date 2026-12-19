package com.tacticalarmory.injury;

public enum HitZone {
    HEAD,
    CHEST,
    LEFT_ARM,
    RIGHT_ARM,
    LEFT_LEG,
    RIGHT_LEG;

    public boolean isLeg() {
        return this == LEFT_LEG || this == RIGHT_LEG;
    }

    public boolean isArm() {
        return this == LEFT_ARM || this == RIGHT_ARM;
    }

    public float damageMultiplier() {
        return switch (this) {
            case HEAD -> 2.6F;
            case CHEST -> 1.15F;
            case LEFT_ARM, RIGHT_ARM -> 0.68F;
            case LEFT_LEG, RIGHT_LEG -> 0.72F;
        };
    }
}
