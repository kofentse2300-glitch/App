package com.yonkofruits.core;

public record AbilityDefinition(
        String id,
        FruitType fruit,
        int slot,
        String keyLabel,
        String displayName,
        String callout,
        int cooldownTicks,
        float energyCost,
        float baseDamage,
        float range,
        float radius,
        boolean terrainBreak,
        int terrainRadius,
        String playerAnimId,
        String vfxEntityType,
        int vfxDurationTicks,
        int primaryColor,
        int secondaryColor
) {
    public float damageForForm(FormDefinition form) {
        if (form == null) return baseDamage;
        return (float) (baseDamage * form.damageMultiplier());
    }
}
