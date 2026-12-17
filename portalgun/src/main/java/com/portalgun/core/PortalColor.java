package com.portalgun.core;

public enum PortalColor {
    BLUE(0, "blue", 0x18A8FF, 0.09f, 0.66f, 1.00f, 0.55f, 0.88f, 1.00f, 1.18f),
    ORANGE(1, "orange", 0xFF7A14, 1.00f, 0.48f, 0.08f, 1.00f, 0.80f, 0.48f, 0.92f);

    public final int id;
    public final String name;
    public final int rgb;
    public final float r, g, b;
    public final float hotR, hotG, hotB;
    public final float firePitch;

    PortalColor(int id, String name, int rgb, float r, float g, float b,
                float hotR, float hotG, float hotB, float firePitch) {
        this.id = id;
        this.name = name;
        this.rgb = rgb;
        this.r = r;
        this.g = g;
        this.b = b;
        this.hotR = hotR;
        this.hotG = hotG;
        this.hotB = hotB;
        this.firePitch = firePitch;
    }

    public PortalColor opposite() {
        return this == BLUE ? ORANGE : BLUE;
    }

    public static PortalColor byId(int id) {
        return id == 1 ? ORANGE : BLUE;
    }
}
