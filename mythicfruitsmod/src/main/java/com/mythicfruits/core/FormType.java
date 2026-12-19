package com.mythicfruits.core;

public enum FormType {
    GUM_BASE(FruitType.GUM_GUM, 0, "Base Rubber", "idle_hero", "nika_run", 1.0f, 1.0f, 0.0f, false, false, 0xB855FF, ""),
    GUM_GEAR_2(FruitType.GUM_GUM, 1, "Gear Second", "idle_hero", "nika_run", 1.35f, 1.45f, 2.0f, false, false, 0xFF6B6B, ""),
    GUM_GEAR_3(FruitType.GUM_GUM, 2, "Gear Third", "idle_hero", "nika_run", 1.6f, 0.92f, 4.0f, false, false, 0xE6B8FF, ""),
    GUM_GEAR_4(FruitType.GUM_GUM, 3, "Gear Fourth: Bounce-Man", "nika_bounce", "nika_bounce", 2.0f, 1.3f, 6.0f, true, false, 0xFF3355, "nika_hagoromo"),
    GUM_GEAR_5(FruitType.GUM_GUM, 4, "Gear Fifth: Sun God Nika", "nika_bounce", "nika_bounce", 2.6f, 1.6f, 10.0f, true, true, 0xFFF8D6, "nika_hagoromo"),

    DRAGON_BASE(FruitType.DRAGON, 0, "Base Scales", "idle_hero", "magnet_march", 1.1f, 1.0f, 2.0f, false, false, 0x20B8D8, ""),
    DRAGON_HYBRID(FruitType.DRAGON, 1, "Hybrid Dragon", "idle_hero", "dragon_dash", 1.95f, 1.35f, 8.0f, true, false, 0x1CE0FF, "dragon_crown"),
    DRAGON_FULL(FruitType.DRAGON, 2, "Full Azure Dragon", "dragon_glide", "dragon_glide", 2.5f, 1.5f, 12.0f, true, true, 0xFF7B29, "dragon_crown"),

    MAGNET_BASE(FruitType.MAGNET, 0, "Magnetized", "idle_hero", "magnet_march", 1.05f, 1.0f, 2.0f, false, false, 0xD93878, ""),
    MAGNET_GIBSON(FruitType.MAGNET, 1, "Punk Gibson Rig", "magnet_march", "magnet_march", 1.85f, 1.1f, 7.0f, false, false, 0xFF3B8E, "magnet_rig"),
    MAGNET_ROTTEN(FruitType.MAGNET, 2, "Punk Rotten Awakening", "magnet_march", "magnet_march", 2.35f, 1.2f, 11.0f, true, false, 0x7CE8FF, "magnet_rig"),

    PHOENIX_BASE(FruitType.PHOENIX, 0, "Blue Ember", "idle_hero", "phoenix_hover", 1.05f, 1.05f, 1.0f, false, true, 0x26AEFF, ""),
    PHOENIX_HYBRID(FruitType.PHOENIX, 1, "Hybrid Phoenix", "phoenix_hover", "phoenix_fly", 1.75f, 1.35f, 6.0f, true, true, 0x35C9FF, "phoenix_wings"),
    PHOENIX_FULL(FruitType.PHOENIX, 2, "Full Mythical Phoenix", "phoenix_hover", "phoenix_fly", 2.25f, 1.65f, 9.0f, true, true, 0xFFD84D, "phoenix_wings");

    private final FruitType fruit;
    private final int index;
    private final String displayName;
    private final String idleAnim;
    private final String moveAnim;
    private final float damageMultiplier;
    private final float speedMultiplier;
    private final float armorBonus;
    private final boolean canFly;
    private final boolean hasAuraBurst;
    private final int vfxColor;
    private final String armorItemId;

    FormType(FruitType fruit, int index, String displayName, String idleAnim, String moveAnim,
             float damageMultiplier, float speedMultiplier, float armorBonus,
             boolean canFly, boolean hasAuraBurst, int vfxColor, String armorItemId) {
        this.fruit = fruit;
        this.index = index;
        this.displayName = displayName;
        this.idleAnim = idleAnim;
        this.moveAnim = moveAnim;
        this.damageMultiplier = damageMultiplier;
        this.speedMultiplier = speedMultiplier;
        this.armorBonus = armorBonus;
        this.canFly = canFly;
        this.hasAuraBurst = hasAuraBurst;
        this.vfxColor = vfxColor;
        this.armorItemId = armorItemId;
    }

    public FruitType getFruit() { return fruit; }
    public int getIndex() { return index; }
    public String getDisplayName() { return displayName; }
    public String getIdleAnim() { return idleAnim; }
    public String getMoveAnim() { return moveAnim; }
    public float getDamageMultiplier() { return damageMultiplier; }
    public float getSpeedMultiplier() { return speedMultiplier; }
    public float getArmorBonus() { return armorBonus; }
    public boolean isCanFly() { return canFly; }
    public boolean isHasAuraBurst() { return hasAuraBurst; }
    public int getVfxColor() { return vfxColor; }
    public String getArmorItemId() { return armorItemId; }
}
