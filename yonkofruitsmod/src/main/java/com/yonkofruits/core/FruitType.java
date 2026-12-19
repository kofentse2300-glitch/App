package com.yonkofruits.core;

public enum FruitType {
    NONE("none", "No Fruit", "—", 0xFFAAAAAA, 0xFF666666),
    GUM_NIKA("gum_nika", "Hito Hito no Mi, Model: Nika", "Gum-Gum / Nika", 0xFFF3ECFF, 0xFFDC2626),
    DRAGON("dragon", "Uo Uo no Mi, Model: Seiryu", "Azure Dragon", 0xFF38BDF8, 0xFFF97316),
    MAGNET("magnet", "Jiki Jiki no Mi", "Magnet Fruit", 0xFFE879F9, 0xFF6366F1),
    PHOENIX("phoenix", "Tori Tori no Mi, Model: Phoenix", "Phoenix Fruit", 0xFF22D3EE, 0xFFFACC15);

    private final String id;
    private final String canonName;
    private final String shortName;
    private final int primaryColor;
    private final int accentColor;

    FruitType(String id, String canonName, String shortName, int primaryColor, int accentColor) {
        this.id = id;
        this.canonName = canonName;
        this.shortName = shortName;
        this.primaryColor = primaryColor;
        this.accentColor = accentColor;
    }

    public String getId() {
        return id;
    }

    public String getCanonName() {
        return canonName;
    }

    public String getShortName() {
        return shortName;
    }

    public int getPrimaryColor() {
        return primaryColor;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public static FruitType byId(String id) {
        if (id == null || id.isEmpty()) return NONE;
        for (FruitType type : values()) {
            if (type.id.equalsIgnoreCase(id) || type.name().equalsIgnoreCase(id)) {
                return type;
            }
        }
        return NONE;
    }
}
