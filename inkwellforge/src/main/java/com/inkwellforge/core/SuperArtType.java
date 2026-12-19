package com.inkwellforge.core;

public enum SuperArtType {
    ENERGY_BEAM("energy_beam", "Energy Beam", 85.0f, 38, "cup_super_beam"),
    INVINCIBILITY_INK("invincibility_ink", "Invincibility Ink", 0.0f, 110, "cup_super_aura"),
    GIANT_PHANTOM("giant_phantom", "Giant Ink Phantom", 110.0f, 56, "cup_super_phantom");

    private final String id;
    private final String displayName;
    private final float totalDamage;
    private final int durationTicks;
    private final String playerAnim;

    SuperArtType(String id, String displayName, float totalDamage, int durationTicks, String playerAnim) {
        this.id = id;
        this.displayName = displayName;
        this.totalDamage = totalDamage;
        this.durationTicks = durationTicks;
        this.playerAnim = playerAnim;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public float getTotalDamage() { return totalDamage; }
    public int getDurationTicks() { return durationTicks; }
    public String getPlayerAnim() { return playerAnim; }

    public SuperArtType next() {
        SuperArtType[] vals = values();
        return vals[(this.ordinal() + 1) % vals.length];
    }
}
