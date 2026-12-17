package com.devilfruitsmod.core;

public record AbilityDef(
        String id,
        String displayName,
        GearForm form,
        AbilitySlot slot,
        boolean shiftVariant,
        int cooldownTicks,
        float damage,
        double range,
        double hitRadius,
        float terrainRadius,
        String animName,
        CameraStyle cameraStyle,
        String shortKeyLabel
) {
    public float cooldownSeconds() {
        return cooldownTicks / 20.0f;
    }

    public boolean breaksTerrain() {
        return terrainRadius > 0.05f;
    }
}
