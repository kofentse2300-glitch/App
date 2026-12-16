package com.spatialmod.ability;

public enum Ability {
    CUT("cut", 30),
    RIFT("rift", 50),
    SINGULARITY("singularity", 260),
    PRISON("prison", 320),
    SHATTER("shatter", 220);

    public final String id;
    public final int cooldown;

    Ability(String id, int cooldown) {
        this.id = id;
        this.cooldown = cooldown;
    }

    public static Ability byId(int i) {
        Ability[] v = values();
        return i >= 0 && i < v.length ? v[i] : null;
    }
}
