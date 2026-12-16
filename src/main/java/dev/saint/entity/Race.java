package dev.saint.entity;

import java.util.Locale;

public enum Race {
    HUMAN("Human"), DRAGONKIN("Dragonkin"), FISHMAN("Fishman"), MERFOLK("Merfolk"), ONI("Oni"), ELF("Elf"), DARK_ELF("Dark Elf"), SAINT("The Saint");

    public final String label;

    Race(String label) {
        this.label = label;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Race of(int i) {
        Race[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
