package com.inkwellforge.core;

public final class ParallaxMath {
    public static final float[] LAYER_SPEEDS = {0.0f, 0.10f, 0.24f, 0.44f, 0.72f};

    private ParallaxMath() {}

    public static float computeScrollOffset(float cameraX, int layerIndex, float wrapWidth) {
        int idx = Math.max(0, Math.min(LAYER_SPEEDS.length - 1, layerIndex));
        if (wrapWidth <= 0.0f) return 0.0f;
        float raw = cameraX * LAYER_SPEEDS[idx];
        float wrapped = raw % wrapWidth;
        return wrapped < 0.0f ? wrapped + wrapWidth : wrapped;
    }

    public static float computeIrisRadius(float progress01, float maxRadius) {
        float t = Math.max(0.0f, Math.min(1.0f, progress01));
        float eased = 1.0f - (float) Math.pow(1.0f - t, 3.0);
        return eased * Math.max(0.0f, maxRadius);
    }

    public static float computeShakeAmount(int shakeTicks, int maxTicks, float amplitude) {
        if (shakeTicks <= 0 || maxTicks <= 0) return 0.0f;
        float ratio = Math.min(1.0f, shakeTicks / (float) maxTicks);
        return amplitude * ratio * ratio;
    }
}
