package com.mythicfruits.core;

public enum FruitType {
    NONE("none", "No Fruit", 0xFFFFFF, 0xAAAAAA),
    GUM_GUM("gum_gum", "Gum-Gum / Nika", 0xB855FF, 0xFFE680),
    DRAGON("dragon", "Azure Dragon", 0x18B8D8, 0xFF7B29),
    MAGNET("magnet", "Magnet (Jiki)", 0xD93878, 0x7CE8FF),
    PHOENIX("phoenix", "Mythical Phoenix", 0x26AEFF, 0xFFD24D);

    private final String id;
    private final String displayName;
    private final int primaryColor;
    private final int accentColor;

    FruitType(String id, String displayName, int primaryColor, int accentColor) {
        this.id = id;
        this.displayName = displayName;
        this.primaryColor = primaryColor;
        this.accentColor = accentColor;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public int getPrimaryColor() { return primaryColor; }
    public int getAccentColor() { return accentColor; }

    public static FruitType fromId(String id) {
        for (FruitType type : values()) {
            if (type.id.equalsIgnoreCase(id)) return type;
        }
        return NONE;
    }
}
