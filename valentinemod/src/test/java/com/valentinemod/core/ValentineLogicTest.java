package com.valentinemod.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ValentineLogicTest {
    @Test
    void fullSeraphSetAndGlideBehavior() {
        assertFalse(ValentineLogic.isFullSeraphSet(3));
        assertTrue(ValentineLogic.isFullSeraphSet(4));
        assertEquals(0.4, ValentineLogic.computeSeraphGlideVy(0.4, false, false), 1e-6);
        assertEquals(-0.10, ValentineLogic.computeSeraphGlideVy(-0.9, true, false), 1e-6);
        assertEquals(-0.14, ValentineLogic.computeSeraphGlideVy(-0.9, false, true), 1e-6);
        assertEquals(-0.18, ValentineLogic.computeSeraphGlideVy(-0.9, false, false), 1e-6);
    }

    @Test
    void seraphFallDamageReduction() {
        assertEquals(10.0f, ValentineLogic.computeSeraphFallDamage(10.0f, 0), 1e-4);
        assertEquals(7.0f, ValentineLogic.computeSeraphFallDamage(10.0f, 2), 1e-4);
        assertEquals(2.0f, ValentineLogic.computeSeraphFallDamage(10.0f, 4), 1e-4);
        assertEquals(0.0f, ValentineLogic.computeSeraphFallDamage(-2.0f, 4), 1e-4);
    }

    @Test
    void rapierComboCyclesAndResets() {
        assertEquals(1, ValentineLogic.nextRapierComboStep(0, 10));
        assertEquals(2, ValentineLogic.nextRapierComboStep(1, 20));
        assertEquals(0, ValentineLogic.nextRapierComboStep(2, 10));
        assertEquals(0, ValentineLogic.nextRapierComboStep(2, 60));
        assertTrue(ValentineLogic.rapierComboMultiplier(2) > ValentineLogic.rapierComboMultiplier(1));
        assertTrue(ValentineLogic.rapierComboMultiplier(1) > ValentineLogic.rapierComboMultiplier(0));
        assertEquals(ValentineConstants.ANIM_RAPIER_FLOURISH, ValentineLogic.rapierAnimForStep(2));
    }

    @Test
    void cupidBowAndCharmMath() {
        assertEquals(0.0f, ValentineLogic.cupidBowPower(0), 1e-6);
        assertEquals(1.0f, ValentineLogic.cupidBowPower(25), 1e-6);
        assertTrue(ValentineLogic.cupidArrowDamage(1.0f, true) > ValentineLogic.cupidArrowDamage(1.0f, false));
        assertTrue(ValentineLogic.cupidArrowHeal(1.0f) > ValentineLogic.cupidArrowHeal(0.0f));
        assertTrue(ValentineLogic.charmDurationTicks(1.0f, 2.0) > ValentineLogic.charmDurationTicks(1.0f, 30.0));
    }

    @Test
    void bouquetHealAndCooldowns() {
        assertEquals(0.0f, ValentineLogic.bouquetHealAmount(10.0, 7.5, false), 1e-6);
        assertTrue(ValentineLogic.bouquetHealAmount(0.0, 7.5, true) > ValentineLogic.bouquetHealAmount(4.0, 7.5, false));
        assertEquals(50, ValentineLogic.remainingCooldown(100, 130, 80));
        assertEquals(0, ValentineLogic.remainingCooldown(100, 200, 80));
    }
}
