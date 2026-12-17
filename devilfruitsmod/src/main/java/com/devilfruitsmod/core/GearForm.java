package com.devilfruitsmod.core;

public enum GearForm {
    BASE(0, "base", "No Gear", "GUM-GUM", 0xFFD9383A, 0xFFF2D0B6, 0, "transform_revert", 0.0, 0, 0),
    GEAR_2(1, "gear_2", "Gear 2", "GEAR SECOND", 0xFFE84A5F, 0xFFFFB5C0, 34, "transform_gear2", 0.34, 1, 0),
    GEAR_3(2, "gear_3", "Gear 3", "GEAR THIRD", 0xFF9E1F2A, 0xFF2B2229, 32, "transform_gear3", 0.06, 0, 1),
    GEAR_4_BOUNCE(3, "gear_4_bounce", "Gear 4: Bounce-Man", "GEAR FOURTH — BOUNCE-MAN", 0xFFB81428, 0xFF1A1419, 42, "transform_gear4_bounce", 0.22, 2, 2),
    GEAR_4_SNAKE(4, "gear_4_snake", "Gear 4: Snake-Man", "GEAR FOURTH — SNAKE-MAN", 0xFFC71B44, 0xFF1D1520, 40, "transform_gear4_snake", 0.44, 2, 1),
    GEAR_5(5, "gear_5", "Gear 5: Nika", "GEAR FIFTH", 0xFFF8F9FC, 0xFFF5C96B, 52, "transform_gear5", 0.42, 3, 2);

    private final int index;
    private final String id;
    private final String displayName;
    private final String titleCard;
    private final int primaryColor;
    private final int secondaryColor;
    private final int cutsceneTicks;
    private final String transformAnim;
    private final double speedBonus;
    private final int maxAirBounces;
    private final int resistanceAmp;

    GearForm(int index, String id, String displayName, String titleCard, int primaryColor, int secondaryColor,
             int cutsceneTicks, String transformAnim, double speedBonus, int maxAirBounces, int resistanceAmp) {
        this.index = index;
        this.id = id;
        this.displayName = displayName;
        this.titleCard = titleCard;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.cutsceneTicks = cutsceneTicks;
        this.transformAnim = transformAnim;
        this.speedBonus = speedBonus;
        this.maxAirBounces = maxAirBounces;
        this.resistanceAmp = resistanceAmp;
    }

    public int getIndex() { return index; }
    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getTitleCard() { return titleCard; }
    public int getPrimaryColor() { return primaryColor; }
    public int getSecondaryColor() { return secondaryColor; }
    public int getCutsceneTicks() { return cutsceneTicks; }
    public String getTransformAnim() { return transformAnim; }
    public double getSpeedBonus() { return speedBonus; }
    public int getMaxAirBounces() { return maxAirBounces; }
    public int getResistanceAmp() { return resistanceAmp; }

    public GearForm next() {
        GearForm[] vals = values();
        return vals[(this.index + 1) % vals.length];
    }

    public static GearForm byIndex(int idx) {
        GearForm[] vals = values();
        if (idx < 0 || idx >= vals.length) return BASE;
        return vals[idx];
    }

    public static GearForm byNameOrAlias(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toLowerCase().replace("-", "_").replace(" ", "_");
        return switch (s) {
            case "base", "0", "none", "no_gear", "nogear" -> BASE;
            case "g2", "2", "gear2", "gear_2", "second" -> GEAR_2;
            case "g3", "3", "gear3", "gear_3", "third" -> GEAR_3;
            case "g4", "4", "b4", "bounce", "bounceman", "bounce_man", "boundman", "gear4_bounce", "gear_4_bounce" -> GEAR_4_BOUNCE;
            case "s4", "snake", "snakeman", "snake_man", "gear4_snake", "gear_4_snake" -> GEAR_4_SNAKE;
            case "g5", "5", "gear5", "gear_5", "fifth", "nika" -> GEAR_5;
            default -> null;
        };
    }

    public boolean isHakiForm() {
        return this == GEAR_3 || this == GEAR_4_BOUNCE || this == GEAR_4_SNAKE || this == GEAR_5;
    }

    public boolean hasCloudScarf() {
        return this == GEAR_4_BOUNCE || this == GEAR_4_SNAKE || this == GEAR_5;
    }
}
