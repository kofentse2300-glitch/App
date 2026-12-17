package com.miraculousmod.core;

public enum DragonStance {
    WIND("Wind Dragon", 0xD8F8FF, 0x5CE1E6, 0),
    WATER("Water Dragon", 0x38A3FF, 0x0066CC, 1),
    LIGHTNING("Lightning Dragon", 0xFFE866, 0xFF9F1C, 2);

    private final String displayName;
    private final int primaryColor;
    private final int secondaryColor;
    private final int index;

    DragonStance(String displayName, int primaryColor, int secondaryColor, int index) {
        this.displayName = displayName;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.index = index;
    }

    public String getDisplayName() { return displayName; }
    public int getPrimaryColor() { return primaryColor; }
    public int getSecondaryColor() { return secondaryColor; }
    public int getIndex() { return index; }

    public DragonStance next() {
        return switch (this) {
            case WIND -> WATER;
            case WATER -> LIGHTNING;
            case LIGHTNING -> WIND;
        };
    }

    public static DragonStance byIndex(int idx) {
        DragonStance[] vals = values();
        return vals[Math.floorMod(idx, vals.length)];
    }
}
