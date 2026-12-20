package com.jujutsukaisen.capability;

public enum AbilitySlot {
    ABILITY_R(0, "R"),
    ABILITY_Z(1, "Z"),
    ABILITY_G(2, "G"),
    ABILITY_X(3, "X"),
    STATE_O(4, "O"),
    DOMAIN_C(5, "C"),
    DASH(6, "SHIFT");

    public static final int COUNT = values().length;

    private final int index;
    private final String label;

    AbilitySlot(int index, String label) {
        this.index = index;
        this.label = label;
    }

    public int getIndex() {
        return index;
    }

    public String getLabel() {
        return label;
    }

    public static AbilitySlot byIndex(int index) {
        for (AbilitySlot slot : values()) {
            if (slot.index == index) {
                return slot;
            }
        }
        return ABILITY_R;
    }
}
