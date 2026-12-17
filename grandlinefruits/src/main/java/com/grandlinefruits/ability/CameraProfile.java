package com.grandlinefruits.ability;

public enum CameraProfile {
    NONE(0, 0f, 0f, 0f),
    PUNCH_IN(10, -2.5f, 0.3f, 0.25f),
    ROCKET_SPEED(14, 14.0f, -0.4f, 0.20f),
    OVERHEAD_AXE(18, 4.0f, -1.6f, 0.45f),
    CULVERIN_WHIP(14, 4.5f, -0.8f, 0.30f),
    COLOSSAL_IMPACT(20, 6.0f, -2.2f, 0.65f),
    BAJRANG_SKY(30, 12.0f, -3.5f, 0.90f);

    private final int durationTicks;
    private final float fovDelta;
    private final float distanceOffset;
    private final float shakeIntensity;

    CameraProfile(int durationTicks, float fovDelta, float distanceOffset, float shakeIntensity) {
        this.durationTicks = durationTicks;
        this.fovDelta = fovDelta;
        this.distanceOffset = distanceOffset;
        this.shakeIntensity = shakeIntensity;
    }

    public int getDurationTicks() { return durationTicks; }
    public float getFovDelta() { return fovDelta; }
    public float getDistanceOffset() { return distanceOffset; }
    public float getShakeIntensity() { return shakeIntensity; }
}
