package com.toonphysics.core;

public enum DoodleKind {
    CREATURE("Living Buddy", false),
    TUNNEL("Painted Tunnel", true),
    DOOR("Painted Door", true),
    ANVIL("ACME Anvil", false),
    SPRING("Bouncy Spring", false),
    BOMB("Cartoon Bomb", false);

    private final String label;
    private final boolean portal;

    DoodleKind(String label, boolean portal) {
        this.label = label;
        this.portal = portal;
    }

    public String getLabel() {
        return label;
    }

    public boolean isPortal() {
        return portal;
    }

    public static DoodleKind byOrdinal(int ord) {
        DoodleKind[] vals = values();
        return vals[Math.floorMod(ord, vals.length)];
    }

    public static DoodleKind byName(String name) {
        if (name == null) return CREATURE;
        for (DoodleKind k : values()) {
            if (k.name().equalsIgnoreCase(name)) return k;
        }
        return CREATURE;
    }
}
