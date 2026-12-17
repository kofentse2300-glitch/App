package com.grandlinefruits.ability;

public enum AbilitySlot {
    R("R"),
    G("G"),
    Z("Z"),
    C("C"),
    X("X"),
    SHIFT_R("Shift+R"),
    SHIFT_X("Shift+X");

    private final String label;

    AbilitySlot(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
