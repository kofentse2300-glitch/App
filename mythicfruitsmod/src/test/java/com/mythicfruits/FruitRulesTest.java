package com.mythicfruits;

import com.mythicfruits.core.AbilityDef;
import com.mythicfruits.core.FormType;
import com.mythicfruits.core.FruitRules;
import com.mythicfruits.core.FruitType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class FruitRulesTest {
    @Test
    void allFourFruitsHaveFiveAbilities() {
        assertEquals(5, AbilityDef.forFruit(FruitType.GUM_GUM).length);
        assertEquals(5, AbilityDef.forFruit(FruitType.DRAGON).length);
        assertEquals(5, AbilityDef.forFruit(FruitType.MAGNET).length);
        assertEquals(5, AbilityDef.forFruit(FruitType.PHOENIX).length);
    }

    @Test
    void formCyclingWrapsAroundCleanly() {
        assertEquals(1, FruitRules.cycleFormIndex(FruitType.GUM_GUM, 0, 1));
        assertEquals(0, FruitRules.cycleFormIndex(FruitType.GUM_GUM, 4, 1));
        assertEquals(4, FruitRules.cycleFormIndex(FruitType.GUM_GUM, 0, -1));
        assertEquals(2, FruitRules.cycleFormIndex(FruitType.PHOENIX, 0, -1));
    }

    @Test
    void damageScalesWithTransformationForm() {
        AbilityDef pistol = AbilityDef.get(FruitType.GUM_GUM, 0);
        assertNotNull(pistol);
        float base = FruitRules.computeAbilityDamage(pistol, FormType.GUM_BASE);
        float gear5 = FruitRules.computeAbilityDamage(pistol, FormType.GUM_GEAR_5);
        assertTrue(gear5 > base * 2.0f);
    }

    @Test
    void elementalImmunitiesMatchOnePieceLore() {
        assertTrue(FruitRules.isImmuneToLightning(FruitType.GUM_GUM));
        assertFalse(FruitRules.isImmuneToLightning(FruitType.MAGNET));
        assertTrue(FruitRules.isImmuneToFallDamage(FruitType.GUM_GUM, 0));
        assertTrue(FruitRules.isImmuneToFallDamage(FruitType.PHOENIX, 0));
        assertTrue(FruitRules.isImmuneToFallDamage(FruitType.DRAGON, 1));
        assertFalse(FruitRules.isImmuneToFallDamage(FruitType.DRAGON, 0));
    }
}
