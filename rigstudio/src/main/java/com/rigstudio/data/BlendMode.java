package com.rigstudio.data;

import java.util.Locale;

public enum BlendMode {
    OVERRIDE("Override"),
    ADDITIVE("Additive");

    private final String label;

    BlendMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String getId() {
        return name().toLowerCase(Locale.ROOT);
    }

    public BlendMode toggle() {
        return this == OVERRIDE ? ADDITIVE : OVERRIDE;
    }

    public static BlendMode fromString(String value) {
        if (value == null) {
            return OVERRIDE;
        }
        return "ADDITIVE".equalsIgnoreCase(value.trim()) ? ADDITIVE : OVERRIDE;
    }
}
