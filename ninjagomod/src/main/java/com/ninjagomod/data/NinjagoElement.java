package com.ninjagomod.data;

public enum NinjagoElement {
    NONE("none", "Unawakened", 0xFF94A3B8, 0xFF475569, "Open Book of Spinjitzu to choose an Element"),
    FIRE("fire", "Fire", 0xFFFF5A1F, 0xFFFBBF24, "Flame Dragon Slash, Rocket Dash, Inferno Nova"),
    LIGHTNING("lightning", "Lightning", 0xFF38BDF8, 0xFFE0F2FE, "Storm Bolt, Thunder Flash, Tempest Skyfall"),
    EARTH("earth", "Earth", 0xFFD97706, 0xFF92400E, "Quake Pillar, Stone Tremor, Tectonic Meteor"),
    ICE("ice", "Ice", 0xFF67E8F9, 0xFFECFEFF, "Frost Lance, Glacial Slide, Absolute Blizzard"),
    GOLDEN("golden", "Ninjutsu Master", 0xFFFACC15, 0xFFFFFBEB, "Golden Dragon Beam, Airjitzu Flight, Spinjitzu Convergence");

    private final String id;
    private final String displayName;
    private final int primaryColor;
    private final int secondaryColor;
    private final String summary;

    NinjagoElement(String id, String displayName, int primaryColor, int secondaryColor, String summary) {
        this.id = id;
        this.displayName = displayName;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.summary = summary;
    }

    public String getId() {
        return id;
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

    public String getSummary() {
        return summary;
    }

    public static NinjagoElement byId(String id) {
        for (NinjagoElement el : values()) {
            if (el.id.equalsIgnoreCase(id)) return el;
        }
        return NONE;
    }
}
