package com.mythicfruits.core;

import java.util.ArrayList;
import java.util.List;

public final class FruitRules {
    private FruitRules() {}

    public static List<FormType> formsFor(FruitType fruit) {
        List<FormType> list = new ArrayList<>();
        for (FormType f : FormType.values()) {
            if (f.getFruit() == fruit) list.add(f);
        }
        return list;
    }

    public static FormType getFormByIndex(FruitType fruit, int index) {
        List<FormType> list = formsFor(fruit);
        if (list.isEmpty()) return null;
        return list.get(Math.max(0, Math.min(index, list.size() - 1)));
    }

    public static int cycleFormIndex(FruitType fruit, int currentIndex, int delta) {
        List<FormType> list = formsFor(fruit);
        if (list.isEmpty()) return 0;
        int n = list.size();
        return ((currentIndex + delta) % n + n) % n;
    }

    public static float computeAbilityDamage(AbilityDef ability, FormType form) {
        if (ability == null) return 0.0f;
        float mult = form != null ? form.getDamageMultiplier() : 1.0f;
        return Math.round(ability.baseDamage() * mult * 10.0f) / 10.0f;
    }

    public static int[] tickCooldowns(int[] cooldowns) {
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) cooldowns[i]--;
        }
        return cooldowns;
    }

    public static float regenStamina(float current, float max, float amount, boolean transformed) {
        float effective = transformed ? amount * 0.72f : amount;
        return Math.min(max, Math.max(0.0f, current + effective));
    }

    public static boolean isImmuneToFallDamage(FruitType fruit, int formIndex) {
        return fruit == FruitType.GUM_GUM || fruit == FruitType.PHOENIX || (fruit == FruitType.DRAGON && formIndex >= 1);
    }

    public static boolean isImmuneToLightning(FruitType fruit) {
        return fruit == FruitType.GUM_GUM;
    }
}
