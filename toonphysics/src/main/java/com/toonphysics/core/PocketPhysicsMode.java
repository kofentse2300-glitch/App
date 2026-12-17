package com.toonphysics.core;

public enum PocketPhysicsMode {
    NORMAL("Normal", 1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0),
    BOUNCY_LOW_G("Bouncy Studio", 0.56F, 1.25F, 0.86F, 1.15F, 1.65F, 14),
    HYPER_SPEED("Hyper-Speed Ink", 0.72F, 1.18F, 0.55F, 1.58F, 1.55F, 24),
    MOON_FLOAT("Moon Slapstick", 0.32F, 1.38F, 0.65F, 1.10F, 1.45F, 36),
    RUBBER_CHAOS("Rubber Chaos", 0.48F, 1.32F, 0.96F, 1.35F, 2.25F, 28);

    public final String label;
    public final float gravityScale;
    public final float jumpScale;
    public final float restitution;
    public final float speedScale;
    public final float squashBoost;
    public final int extraCoyoteTicks;

    PocketPhysicsMode(String label, float gravityScale, float jumpScale, float restitution,
                      float speedScale, float squashBoost, int extraCoyoteTicks) {
        this.label = label;
        this.gravityScale = gravityScale;
        this.jumpScale = jumpScale;
        this.restitution = restitution;
        this.speedScale = speedScale;
        this.squashBoost = squashBoost;
        this.extraCoyoteTicks = extraCoyoteTicks;
    }

    public static PocketPhysicsMode byOrdinal(int ord) {
        PocketPhysicsMode[] vals = values();
        return vals[Math.floorMod(ord, vals.length)];
    }

    public static PocketPhysicsMode byName(String name) {
        if (name == null) return BOUNCY_LOW_G;
        for (PocketPhysicsMode m : values()) {
            if (m.name().equalsIgnoreCase(name)) return m;
        }
        return BOUNCY_LOW_G;
    }
}
