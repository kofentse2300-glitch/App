package com.yonkofruits.core;

public record FormDefinition(
        String id,
        String displayName,
        FruitType fruit,
        int index,
        boolean canFly,
        boolean hidePlayerBody,
        double armorBonus,
        double damageMultiplier,
        double speedBonus,
        String avatarModelId,
        String idleAnimId,
        String moveAnimId,
        String transformAnimId,
        String callout,
        int auraColor
) {}
