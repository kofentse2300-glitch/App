package com.blockbody.body;

import net.minecraft.network.chat.Component;

public enum BodySlot {
    MAIN_ARM(0, "main_arm", 34, 10, 0),
    TORSO(1, "torso", 52, 10, 1),
    OFF_ARM(2, "off_arm", 70, 10, 2),
    HEART(3, "heart", 52, 30, 3),
    LEFT_LEG(4, "left_leg", 43, 50, 4),
    RIGHT_LEG(5, "right_leg", 61, 50, 5);

    private final int index;
    private final String key;
    private final int invX;
    private final int invY;
    private final int iconIndex;

    BodySlot(int index, String key, int invX, int invY, int iconIndex) {
        this.index = index;
        this.key = key;
        this.invX = invX;
        this.invY = invY;
        this.iconIndex = iconIndex;
    }

    public int index() {
        return index;
    }

    public String key() {
        return key;
    }

    public int invX() {
        return invX;
    }

    public int invY() {
        return invY;
    }

    public int iconIndex() {
        return iconIndex;
    }

    public Component displayName() {
        return Component.translatable("gui.blockbody.slot." + key);
    }

    public static BodySlot byIndex(int idx) {
        BodySlot[] vals = values();
        if (idx < 0 || idx >= vals.length) {
            return TORSO;
        }
        return vals[idx];
    }
}
