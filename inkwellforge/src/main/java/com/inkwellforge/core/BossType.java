package com.inkwellforge.core;

public enum BossType {
    BARON_ROOT(
            "baron_root",
            "Baron Root-Rot",
            "The Root-Rot Greenhouse",
            420.0f,
            0.66f,
            0.33f,
            0x2B4C3F,
            0x9EE06F,
            0xE6B95E,
            0
    ),
    BRASS_AUTOMATON(
            "brass_automaton",
            "Brass Automaton",
            "The Diesel Foundry",
            510.0f,
            0.67f,
            0.34f,
            0x3B2B22,
            0xF0A23A,
            0xD94E3B,
            256
    ),
    KING_ROLLER(
            "king_roller",
            "King High-Roller",
            "The Velvet Casino",
            600.0f,
            0.65f,
            0.32f,
            0x2A1632,
            0xF53B7D,
            0xFFD452,
            512
    );

    private final String id;
    private final String displayName;
    private final String stageTitle;
    private final float maxHealth;
    private final float phase2Threshold;
    private final float phase3Threshold;
    private final int skyTint;
    private final int accentColor;
    private final int trimColor;
    private final int arenaOffsetX;

    BossType(String id, String displayName, String stageTitle, float maxHealth,
             float phase2Threshold, float phase3Threshold,
             int skyTint, int accentColor, int trimColor, int arenaOffsetX) {
        this.id = id;
        this.displayName = displayName;
        this.stageTitle = stageTitle;
        this.maxHealth = maxHealth;
        this.phase2Threshold = phase2Threshold;
        this.phase3Threshold = phase3Threshold;
        this.skyTint = skyTint;
        this.accentColor = accentColor;
        this.trimColor = trimColor;
        this.arenaOffsetX = arenaOffsetX;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getStageTitle() { return stageTitle; }
    public float getMaxHealth() { return maxHealth; }
    public float getPhase2Threshold() { return phase2Threshold; }
    public float getPhase3Threshold() { return phase3Threshold; }
    public int getSkyTint() { return skyTint; }
    public int getAccentColor() { return accentColor; }
    public int getTrimColor() { return trimColor; }
    public int getArenaOffsetX() { return arenaOffsetX; }

    public static BossType byId(String id) {
        if (id == null) return BARON_ROOT;
        for (BossType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return BARON_ROOT;
    }

    public BossType next() {
        BossType[] vals = values();
        return vals[(this.ordinal() + 1) % vals.length];
    }
}
