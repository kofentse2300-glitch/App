package com.jujutsukaisen.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombatLogicTest {

    @Test
    void comboTimingDefinesAllFiveDistinctSteps() {
        assertEquals(5, ComboTiming.getStepCount());
        assertEquals("combo_1_jab", ComboTiming.getStep(0).animationName());
        assertEquals("combo_2_cross", ComboTiming.getStep(1).animationName());
        assertEquals("combo_3_spin_kick", ComboTiming.getStep(2).animationName());
        assertEquals("combo_4_uppercut", ComboTiming.getStep(3).animationName());
        assertEquals("combo_5_heavy_slam", ComboTiming.getStep(4).animationName());

        // Uppercut launches upward; heavy slam drives downward
        assertTrue(ComboTiming.getStep(3).knockbackVertical() > 0.4);
        assertTrue(ComboTiming.getStep(4).knockbackVertical() < -0.3);
        assertTrue(ComboTiming.getStep(4).isFinisher());
        assertTrue(ComboTiming.getStep(4).baseDamage() > ComboTiming.getStep(0).baseDamage());
    }

    @Test
    void hitConeRejectsBehindAndOutOfRangeTargets() {
        assertTrue(BlackFlashMath.isInHitCone(0, 0, 1, 0, 0, 2.5, 4.0, 0.25));
        assertFalse(BlackFlashMath.isInHitCone(0, 0, 1, 0, 0, -2.0, 4.0, 0.25));
        assertFalse(BlackFlashMath.isInHitCone(0, 0, 1, 0, 0, 6.0, 4.0, 0.25));
        assertTrue(BlackFlashMath.isInHitCone(1, 0, 0, 1.5, 0.2, 0.4, 3.5, 0.25));
    }

    @Test
    void blackFlashTimingCooldownAndDamageScaleCorrectly() {
        assertTrue(BlackFlashMath.isPrecisionTiming(10));
        assertFalse(BlackFlashMath.isPrecisionTiming(2));
        assertFalse(BlackFlashMath.isPrecisionTiming(25));

        assertTrue(BlackFlashMath.shouldTriggerBlackFlash(true, false, 10, 0, 0.1));
        assertFalse(BlackFlashMath.shouldTriggerBlackFlash(true, true, 10, 20, 0.01));
        assertTrue(BlackFlashMath.shouldTriggerBlackFlash(false, true, 0, 0, 0.05));
        assertFalse(BlackFlashMath.shouldTriggerBlackFlash(false, false, 0, 0, 0.01));

        float base = 10.0F;
        assertEquals(10.0F, BlackFlashMath.computeHitDamage(base, false, false), 0.001F);
        assertEquals(13.8F, BlackFlashMath.computeHitDamage(base, true, false), 0.001F);
        assertEquals(13.8F * 2.5F, BlackFlashMath.computeHitDamage(base, true, true), 0.001F);
    }
}
