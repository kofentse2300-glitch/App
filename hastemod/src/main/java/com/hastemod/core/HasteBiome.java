package com.hastemod.core;

public enum HasteBiome {
    MEADOW(
            "Sky Meadow",
            0xFF71B8FF,
            0xFFC8EFFF,
            0xFF79C448,
            0xFF5FA533,
            0xFFD9C08B,
            0xFFC9AE74,
            0xFF4F942B,
            0xFF9159A8,
            false,
            0xFFE958C6,
            0xFF63E6FF
    ),
    VOLCANIC(
            "Scorched Highway",
            0xFF5B93E8,
            0xFFB8D8F5,
            0xFF4B505A,
            0xFF31353D,
            0xFF3C3F47,
            0xFFFFD01F,
            0xFF3C8EC9,
            0xFFFF7A1A,
            true,
            0xFFFF46C8,
            0xFF45E4FF
    ),
    DESERT(
            "Sunken Foundry",
            0xFF75CFD6,
            0xFFD6F2DA,
            0xFFE9AE46,
            0xFFCF8A2A,
            0xFF4A4E54,
            0xFF48E6C6,
            0xFF4A8C3F,
            0xFF4BE6C8,
            true,
            0xFF35E3C2,
            0xFFFFC14D
    );

    public final String displayName;
    public final int skyTop;
    public final int skyHorizon;
    public final int terrainMain;
    public final int terrainShade;
    public final int roadColor;
    public final int stripeColor;
    public final int propPrimary;
    public final int propAccent;
    public final boolean hasHighway;
    public final int crackPrimary;
    public final int crackSecondary;

    HasteBiome(String displayName, int skyTop, int skyHorizon, int terrainMain, int terrainShade,
               int roadColor, int stripeColor, int propPrimary, int propAccent, boolean hasHighway,
               int crackPrimary, int crackSecondary) {
        this.displayName = displayName;
        this.skyTop = skyTop;
        this.skyHorizon = skyHorizon;
        this.terrainMain = terrainMain;
        this.terrainShade = terrainShade;
        this.roadColor = roadColor;
        this.stripeColor = stripeColor;
        this.propPrimary = propPrimary;
        this.propAccent = propAccent;
        this.hasHighway = hasHighway;
        this.crackPrimary = crackPrimary;
        this.crackSecondary = crackSecondary;
    }

    public HasteBiome next() {
        HasteBiome[] vals = values();
        return vals[(this.ordinal() + 1) % vals.length];
    }

    public static HasteBiome fromName(String name) {
        if (name == null) return MEADOW;
        for (HasteBiome b : values()) {
            if (b.name().equalsIgnoreCase(name)) return b;
        }
        return MEADOW;
    }
}
