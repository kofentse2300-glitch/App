package com.inkwellforge.core;

public enum WeaponType {
    PEASHOOTER("peashooter", "Peashooter", 4.5f, 4, 1.35f, 1, 0.0f, 18.0f, 0x3FD8FF, "cup_shoot_peashooter"),
    SPREAD("spread", "Spread Shot", 2.4f, 6, 1.15f, 5, 16.0f, 24.0f, 0xFF425E, "cup_shoot_spread"),
    CHASER("chaser", "Chaser", 2.8f, 5, 0.92f, 1, 0.0f, 16.0f, 0x45F29D, "cup_shoot_chaser"),
    LOBBER("lobber", "Lobber", 11.5f, 14, 0.72f, 1, 0.0f, 28.0f, 0x9C6DFF, "cup_shoot_lobber");

    private final String id;
    private final String displayName;
    private final float baseDamage;
    private final int cooldownTicks;
    private final float projectileSpeed;
    private final int pellets;
    private final float spreadDegrees;
    private final float exDamage;
    private final int colorHex;
    private final String playerAnim;

    WeaponType(String id, String displayName, float baseDamage, int cooldownTicks,
               float projectileSpeed, int pellets, float spreadDegrees,
               float exDamage, int colorHex, String playerAnim) {
        this.id = id;
        this.displayName = displayName;
        this.baseDamage = baseDamage;
        this.cooldownTicks = cooldownTicks;
        this.projectileSpeed = projectileSpeed;
        this.pellets = pellets;
        this.spreadDegrees = spreadDegrees;
        this.exDamage = exDamage;
        this.colorHex = colorHex;
        this.playerAnim = playerAnim;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public float getBaseDamage() { return baseDamage; }
    public int getCooldownTicks() { return cooldownTicks; }
    public float getProjectileSpeed() { return projectileSpeed; }
    public int getPellets() { return pellets; }
    public float getSpreadDegrees() { return spreadDegrees; }
    public float getExDamage() { return exDamage; }
    public int getColorHex() { return colorHex; }
    public String getPlayerAnim() { return playerAnim; }

    public WeaponType next() {
        WeaponType[] vals = values();
        return vals[(this.ordinal() + 1) % vals.length];
    }

    public static WeaponType byId(String id) {
        if (id == null) return PEASHOOTER;
        for (WeaponType w : values()) {
            if (w.id.equalsIgnoreCase(id)) return w;
        }
        return PEASHOOTER;
    }
}
