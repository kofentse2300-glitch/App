package com.toonphysics.core;

/**
 * Pure math utilities for rubber-hose animation, volume-preserving squash-and-stretch,
 * spring-damper physics, pinball rubber bounce, stepped on-twos quantization, and easing.
 */
public final class CartoonMath {
    private CartoonMath() {}

    public enum Easing {
        LINEAR, EASE_IN_OUT, OVERSHOOT, ELASTIC, BOUNCE, STEP;
        public static Easing byOrdinal(int ord) {
            Easing[] vals = values();
            return vals[Math.floorMod(ord, vals.length)];
        }
    }

    public enum StepMode {
        SMOOTH("Smooth Elastic"),
        ON_TWOS("Stepped 12fps"),
        SNAPPY("Snappy Smear"),
        JELLY("Jelly Wobble");

        public final String label;
        StepMode(String label) { this.label = label; }
        public static StepMode byOrdinal(int ord) {
            StepMode[] vals = values();
            return vals[Math.floorMod(ord, vals.length)];
        }
    }

    public static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    public static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float applyStepMode(float ticks, StepMode mode) {
        if (mode == StepMode.ON_TWOS) {
            float step = 20.0F / 12.0F;
            return (float) Math.floor(ticks / step) * step;
        }
        if (mode == StepMode.SNAPPY) {
            float frac = ticks - (float) Math.floor(ticks);
            float snapped = frac < 0.25F ? 0.0F : (frac > 0.75F ? 1.0F : (frac - 0.25F) * 2.0F);
            return (float) Math.floor(ticks) + snapped;
        }
        return ticks;
    }

    public static float ease(float t, Easing easing) {
        float u = clamp(t, 0.0F, 1.0F);
        return switch (easing) {
            case LINEAR -> u;
            case STEP -> u < 1.0F ? 0.0F : 1.0F;
            case EASE_IN_OUT -> u * u * (3.0F - 2.0F * u);
            case OVERSHOOT -> {
                float c1 = 2.35F;
                float c3 = c1 + 1.0F;
                float k = u - 1.0F;
                yield 1.0F + c3 * k * k * k + c1 * k * k;
            }
            case ELASTIC -> {
                if (u == 0.0F || u == 1.0F) yield u;
                float c4 = (float) ((2.0 * Math.PI) / 2.5);
                yield (float) (Math.pow(2.0, -8.5 * u) * Math.sin((u * 9.2 - 0.65) * c4) + 1.0);
            }
            case BOUNCE -> {
                float n1 = 7.5625F;
                float d1 = 2.75F;
                if (u < 1.0F / d1) yield n1 * u * u;
                else if (u < 2.0F / d1) { u -= 1.5F / d1; yield n1 * u * u + 0.75F; }
                else if (u < 2.5F / d1) { u -= 2.25F / d1; yield n1 * u * u + 0.9375F; }
                else { u -= 2.625F / d1; yield n1 * u * u + 0.984375F; }
            }
        };
    }

    public static float lateralScaleForVolume(float scaleY, float preserveFactor) {
        float safeY = clamp(scaleY, 0.07F, 3.4F);
        float ideal = (float) (1.0 / Math.sqrt(safeY));
        return clamp(lerp(1.0F, ideal, clamp(preserveFactor, 0.0F, 1.45F)), 0.34F, 2.65F);
    }

    public static float[] stepSpring(float value, float velocity, float target,
                                     float stiffness, float damping, float dt) {
        float force = (target - value) * stiffness;
        float nextVel = velocity + force * dt;
        float damp = (float) Math.exp(-Math.max(0.05F, damping) * dt);
        nextVel *= damp;
        float nextVal = value + nextVel * dt;
        if (!Float.isFinite(nextVal) || !Float.isFinite(nextVel)) {
            return new float[]{target, 0.0F};
        }
        return new float[]{clamp(nextVal, 0.06F, 4.2F), clamp(nextVel, -48.0F, 48.0F)};
    }

    public static float quadBezier(float p0, float p1, float p2, float t) {
        float inv = 1.0F - t;
        return inv * inv * p0 + 2.0F * inv * t * p1 + t * t * p2;
    }

    public static float targetScaleYFromVelocity(double vy, float intensity) {
        float stretch = clamp((float) Math.abs(vy) * 0.68F * intensity, 0.0F, 1.25F * intensity);
        if (vy > 0.06) return clamp(1.0F + stretch, 0.5F, 2.65F);
        if (vy < -0.14) return clamp(1.0F + stretch * 0.96F, 0.5F, 2.65F);
        return 1.0F;
    }

    /** Computes rubber-ball rebound speed from downward impact velocity. */
    public static double computeReboundVy(double impactVy, float restitution, double minVy, double maxVy) {
        if (impactVy >= 0.0) return 0.0;
        double raw = (-impactVy) * clamp(restitution, 0.0F, 1.2F);
        return clamp(raw, minVy, maxVy);
    }

    /** Computes rising Super Boing jump velocity for chain 1..3. */
    public static double computeBoingVy(int chain, float jumpScale) {
        int c = Math.max(1, Math.min(3, chain));
        return (0.98 + (c - 1) * 0.24) * Math.max(0.5F, jumpScale);
    }
}
