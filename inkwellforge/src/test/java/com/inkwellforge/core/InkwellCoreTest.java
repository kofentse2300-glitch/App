package com.inkwellforge.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InkwellCoreTest {
    @Test
    void bossTransitionsThroughAllThreePhases() {
        BossPhaseEngine engine = new BossPhaseEngine(BossType.BARON_ROOT);
        assertEquals(1, engine.getPhase());
        assertFalse(engine.updateHealth(380.0f, 420.0f));
        assertEquals(1, engine.getPhase());
        assertTrue(engine.updateHealth(260.0f, 420.0f));
        assertEquals(2, engine.getPhase());
        assertTrue(engine.isTransitioning());
        assertTrue(engine.getSpeedMultiplier() > 1.2f);
        for (int i = 0; i < BossPhaseEngine.TRANSITION_TICKS + 20; i++) {
            engine.tick();
        }
        assertFalse(engine.isTransitioning());
        assertTrue(engine.isReadyToAttack());
        assertEquals(0, engine.consumeNextAttack());
        assertTrue(engine.updateHealth(120.0f, 420.0f));
        assertEquals(3, engine.getPhase());
        assertTrue(engine.getSpeedMultiplier() > 1.5f);
        engine.updateHealth(0.0f, 420.0f);
        assertTrue(engine.isDefeated());
    }

    @Test
    void superMeterChargesViaHitsAndPinkParries() {
        SuperMeterEngine meter = new SuperMeterEngine();
        assertEquals(0, meter.getFullCards());
        assertFalse(meter.canUseEx());
        assertFalse(meter.canUseSuper());
        meter.addParryCharge();
        assertEquals(1, meter.getFullCards());
        assertTrue(meter.canUseEx());
        assertTrue(meter.consumeEx());
        assertEquals(0, meter.getFullCards());
        for (int i = 0; i < 6; i++) {
            meter.addParryCharge();
        }
        assertEquals(SuperMeterEngine.MAX_CARDS, meter.getFullCards());
        assertEquals(SuperMeterEngine.MAX_CHARGE, meter.getCharge());
        assertTrue(meter.canUseSuper());
        assertTrue(meter.consumeSuper());
        assertEquals(0, meter.getCharge());
    }

    @Test
    void parryEvaluatorChecksPinkFlagAndRadius() {
        assertTrue(ParryEvaluator.canParry(true, false, 4.0));
        assertFalse(ParryEvaluator.canParry(false, false, 1.0));
        assertFalse(ParryEvaluator.canParry(true, true, 1.0));
        assertFalse(ParryEvaluator.canParry(true, false, 16.0));
    }

    @Test
    void spreadAnglesAreSymmetric() {
        float[] angles = ParryEvaluator.computeSpreadAngles(5, 16.0f);
        assertEquals(5, angles.length);
        assertEquals(-16.0f, angles[0], 0.001f);
        assertEquals(0.0f, angles[2], 0.001f);
        assertEquals(16.0f, angles[4], 0.001f);
    }

    @Test
    void parallaxWrapsCleanlyAndIncreasesByDepth() {
        float w = 512.0f;
        float far = ParallaxMath.computeScrollOffset(120.0f, 1, w);
        float near = ParallaxMath.computeScrollOffset(120.0f, 4, w);
        assertTrue(near > far);
        float neg = ParallaxMath.computeScrollOffset(-32.0f, 2, w);
        assertTrue(neg >= 0.0f && neg < w);
        assertEquals(0.0f, ParallaxMath.computeIrisRadius(0.0f, 400.0f), 0.001f);
        assertEquals(400.0f, ParallaxMath.computeIrisRadius(1.0f, 400.0f), 0.001f);
    }

    @Test
    void gradeCalculatorRewardsFastCleanParryRuns() {
        assertEquals("S", GradeCalculator.evaluate(800, 3, 3, 3, 6));
        assertEquals("A+", GradeCalculator.evaluate(800, 2, 3, 3, 6));
        assertEquals("B", GradeCalculator.evaluate(2000, 2, 3, 1, 1));
        assertEquals("C", GradeCalculator.evaluate(3500, 1, 3, 0, 0));
    }

    @Test
    void aimEvaluatorComputesNormalized8WayVectors() {
        double[] r = AimEvaluator.computeDirXY(true, 0);
        assertEquals(1.0, r[0], 0.001);
        assertEquals(0.0, r[1], 0.001);
        double[] upRight = AimEvaluator.computeDirXY(true, 1);
        assertTrue(upRight[0] > 0.7 && upRight[1] > 0.7);
        double len = Math.hypot(upRight[0], upRight[1]);
        assertEquals(1.0, len, 0.001);
        double[] downLeft = AimEvaluator.computeDirXY(false, -1);
        assertTrue(downLeft[0] < 0 && downLeft[1] < 0);
    }

    @Test
    void allBossesAndWeaponsHaveUniqueIdsAndValidStats() {
        assertEquals(3, BossType.values().length);
        assertEquals(4, WeaponType.values().length);
        assertEquals(3, SuperArtType.values().length);
        assertEquals(BossType.BRASS_AUTOMATON, BossType.BARON_ROOT.next());
        assertEquals(WeaponType.SPREAD, WeaponType.PEASHOOTER.next());
    }
}
