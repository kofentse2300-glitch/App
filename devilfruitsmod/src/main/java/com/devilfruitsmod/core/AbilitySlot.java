package com.devilfruitsmod.core;

public enum AbilitySlot {
    R("R"),
    G("G"),
    Z("Z"),
    C("C"),
    X("X"),
    V("V");

    private final String label;

    AbilitySlot(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    public static AbilitySlot byOrdinal(int ord) {
        AbilitySlot[] vals = values();
        if (ord < 0 || ord >= vals.length) return R;
        return vals[ord];
    }
}
