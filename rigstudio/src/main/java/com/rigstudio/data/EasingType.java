package com.rigstudio.data;

import java.util.Locale;

public enum EasingType {
    LINEAR("Linear"),
    EASE_IN("Ease In"),
    EASE_OUT("Ease Out"),
    EASE_IN_OUT("Ease In-Out"),
    SMOOTHSTEP("Smooth"),
    STEP("Step"),
    BOUNCE("Bounce");

    private final String label;

    EasingType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String getId() {
        return name().toLowerCase(Locale.ROOT);
    }

    public float apply(float rawT) {
        float t = Math.max(0.0F, Math.min(1.0F, rawT));
        return switch (this) {
            case LINEAR -> t;
            case EASE_IN -> t * t * t;
            case EASE_OUT -> {
                float u = 1.0F - t;
                yield 1.0F - u * u * u;
            }
            case EASE_IN_OUT -> t < 0.5F
                    ? 4.0F * t * t * t
                    : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
            case SMOOTHSTEP -> t * t * (3.0F - 2.0F * t);
            case STEP -> t >= 1.0F ? 1.0F : 0.0F;
            case BOUNCE -> easeOutBounce(t);
        };
    }

    private static float easeOutBounce(float x) {
        float n1 = 7.5625F;
        float d1 = 2.75F;
        if (x < 1.0F / d1) {
            return n1 * x * x;
        } else if (x < 2.0F / d1) {
            x -= 1.5F / d1;
            return n1 * x * x + 0.75F;
        } else if (x < 2.5F / d1) {
            x -= 2.25F / d1;
            return n1 * x * x + 0.9375F;
        } else {
            x -= 2.625F / d1;
            return n1 * x * x + 0.984375F;
        }
    }

    public static EasingType fromString(String value) {
        if (value == null || value.isBlank()) {
            return EASE_IN_OUT;
        }
        String norm = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if ("SMOOTH".equals(norm)) {
            return SMOOTHSTEP;
        }
        for (EasingType type : values()) {
            if (type.name().equals(norm)) {
                return type;
            }
        }
        return EASE_IN_OUT;
    }

    public EasingType next() {
        EasingType[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }
}
