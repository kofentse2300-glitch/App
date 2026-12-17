package com.grandlinefruits.ability;

public enum GearForm {
    NO_GEAR("no_gear", "No Gear", 0xF7EFE2, 0xE63946, 0.0f, 0.0f, 0, 18, "transform_base", "rubber_snap"),
    GEAR_2("gear_2", "Gear 2", 0xFF6B8B, 0xFF3366, 0.14f, 0.05f, 3, 28, "transform_gear2", "gear2_steam"),
    GEAR_3("gear_3", "Gear 3", 0xB873FF, 0x5D2E8C, 0.02f, 0.02f, 6, 28, "transform_gear3", "gear3_inflate"),
    GEAR_4_BOUNCE("gear_4_bounce", "Gear 4: Bounce-Man", 0xFF3B5C, 0x2B193D, 0.09f, 0.14f, 10, 32, "transform_gear4_bounce", "gear4_bounce"),
    GEAR_4_SNAKE("gear_4_snake", "Gear 4: Snake-Man", 0xC24BFF, 0x1E1233, 0.18f, 0.08f, 8, 30, "transform_gear4_snake", "haki_clash"),
    GEAR_5("gear_5", "Gear 5: Nika", 0xFFF7D6, 0xFFD166, 0.16f, 0.18f, 12, 36, "transform_gear5", "gear5_drums");

    private final String id;
    private final String displayName;
    private final int primaryColor;
    private final int accentColor;
    private final float speedBonus;
    private final float jumpBoost;
    private final int hakiArmor;
    private final int cutsceneTicks;
    private final String transformAnim;
    private final String transformSound;

    GearForm(String id, String displayName, int primaryColor, int accentColor,
             float speedBonus, float jumpBoost, int hakiArmor, int cutsceneTicks,
             String transformAnim, String transformSound) {
        this.id = id;
        this.displayName = displayName;
        this.primaryColor = primaryColor;
        this.accentColor = accentColor;
        this.speedBonus = speedBonus;
        this.jumpBoost = jumpBoost;
        this.hakiArmor = hakiArmor;
        this.cutsceneTicks = cutsceneTicks;
        this.transformAnim = transformAnim;
        this.transformSound = transformSound;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public int getPrimaryColor() { return primaryColor; }
    public int getAccentColor() { return accentColor; }
    public float getSpeedBonus() { return speedBonus; }
    public float getJumpBoost() { return jumpBoost; }
    public int getHakiArmor() { return hakiArmor; }
    public int getCutsceneTicks() { return cutsceneTicks; }
    public String getTransformAnim() { return transformAnim; }
    public String getTransformSound() { return transformSound; }

    public GearForm next() {
        GearForm[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static GearForm byId(String id) {
        for (GearForm f : values()) {
            if (f.id.equals(id)) return f;
        }
        return NO_GEAR;
    }
}
