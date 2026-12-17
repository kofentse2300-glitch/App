package com.devilfruitsmod.core;

public enum CameraStyle {
    NONE(0),
    RED_HAWK(18),
    GIANT_AXE(22),
    GRIZZLY_MAGNUM(18),
    RED_ROC(22),
    KING_KONG_GUN(26),
    RHINO_SCHNEIDER(16),
    JET_KING_KONG_GUN(22),
    STAR_GUN(18),
    GIGANT(20),
    LIGHTNING_GRAB(22),
    BAJRANG_GUN(32);

    private final int durationTicks;

    CameraStyle(int durationTicks) {
        this.durationTicks = durationTicks;
    }

    public int getDurationTicks() { return durationTicks; }

    public static CameraStyle byOrdinal(int ord) {
        CameraStyle[] vals = values();
        if (ord < 0 || ord >= vals.length) return NONE;
        return vals[ord];
    }
}
