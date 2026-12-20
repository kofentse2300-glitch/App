package com.jujutsukaisen.capability;

public enum CursedTechnique {
    NONE(0, "none", "Unawakened", 0xFF7B8FA6, 0xFF394459),
    LIMITLESS(1, "limitless", "Limitless", 0xFF3CE0FF, 0xFF7A4BFF),
    SHRINE(2, "shrine", "Shrine", 0xFFFF2436, 0xFF2B050B);

    private final int id;
    private final String serializedName;
    private final String displayName;
    private final int primaryColor;
    private final int secondaryColor;

    CursedTechnique(int id, String serializedName, String displayName, int primaryColor, int secondaryColor) {
        this.id = id;
        this.serializedName = serializedName;
        this.displayName = displayName;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
    }

    public int getId() {
        return id;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getPrimaryColor() {
        return primaryColor;
    }

    public int getSecondaryColor() {
        return secondaryColor;
    }

    public static CursedTechnique byId(int id) {
        for (CursedTechnique technique : values()) {
            if (technique.id == id) {
                return technique;
            }
        }
        return NONE;
    }

    public static CursedTechnique byName(String name) {
        if (name == null) {
            return NONE;
        }
        String normalized = name.trim().toLowerCase();
        for (CursedTechnique technique : values()) {
            if (technique.serializedName.equals(normalized)) {
                return technique;
            }
        }
        return NONE;
    }

    public CursedTechnique nextPlayable() {
        return switch (this) {
            case NONE -> LIMITLESS;
            case LIMITLESS -> SHRINE;
            case SHRINE -> LIMITLESS;
        };
    }
}
