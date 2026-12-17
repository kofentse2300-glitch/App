package com.miraculousmod;

import com.miraculousmod.core.ComboEngine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ComboEngineTest {
    @Test
    void fourHitChainTriggersShortComboCooldownAndPreservesRank() {
        ComboEngine engine = new ComboEngine();
        assertTrue(ComboEngine.BASE_COMBO_COOLDOWN_TICKS <= 12, "Combo cooldown should stay snappy");
        assertTrue(ComboEngine.MIN_COMBO_COOLDOWN_TICKS <= 5, "Woven combo cooldown should stay snappy");

        for (int expected = 1; expected <= 4; expected++) {
            var out = engine.trySwing();
            assertEquals(ComboEngine.Status.EXECUTED, out.status(), "Step " + expected + " should execute");
            assertEquals(expected, out.stepNumber());
            assertEquals(expected == 4, out.isFinisher());
            assertEquals(expected, out.chainCount());
            if (expected < 4) {
                assertFalse(out.triggeredCooldown());
                assertEquals(ComboEngine.Status.SWING_BUSY, engine.trySwing().status());
                for (int t = 0; t < 5; t++) engine.tick();
            } else {
                assertTrue(out.triggeredCooldown());
                assertEquals(ComboEngine.BASE_COMBO_COOLDOWN_TICKS, engine.getComboCooldownTicks());
            }
        }
        assertEquals(ComboEngine.Status.ON_COOLDOWN, engine.trySwing().status());
        for (int t = 0; t < ComboEngine.BASE_COMBO_COOLDOWN_TICKS; t++) engine.tick();
        assertEquals(0, engine.getComboCooldownTicks());
        assertEquals(4, engine.getChainCount());
        var next = engine.trySwing();
        assertEquals(ComboEngine.Status.EXECUTED, next.status());
        assertEquals(5, next.chainCount());
        assertEquals(1, next.stepNumber());
    }

    @Test
    void skillWeavingExtendsComboAndReducesCooldown() {
        ComboEngine engine = new ComboEngine();
        for (int i = 0; i < 3; i++) {
            assertEquals(ComboEngine.Status.EXECUTED, engine.trySwing().status());
            for (int t = 0; t < 5; t++) engine.tick();
        }
        engine.weaveSkill(false);
        assertEquals(4, engine.getChainCount());
        assertEquals(1, engine.getNextStep());
        assertEquals(0, engine.getComboCooldownTicks());

        for (int i = 0; i < 4; i++) {
            assertEquals(ComboEngine.Status.EXECUTED, engine.trySwing().status());
            if (i < 3) for (int t = 0; t < 5; t++) engine.tick();
        }
        assertTrue(engine.getComboCooldownTicks() > 0);
        assertTrue(engine.getComboCooldownTicks() < ComboEngine.BASE_COMBO_COOLDOWN_TICKS);
        int cdBefore = engine.getComboCooldownTicks();
        engine.weaveSkill(true);
        assertTrue(engine.getComboCooldownTicks() < cdBefore);
    }

    @Test
    void comboDecaysCleanlyWhenIdle() {
        ComboEngine engine = new ComboEngine();
        engine.trySwing();
        assertEquals(1, engine.getChainCount());
        for (int t = 0; t < ComboEngine.DECAY_WINDOW_TICKS + 2; t++) engine.tick();
        assertEquals(0, engine.getChainCount());
        assertEquals(1, engine.getNextStep());
    }

    @Test
    void rankEscalatesToMiraculous() {
        assertEquals("D", ComboEngine.computeRank(1));
        assertEquals("C", ComboEngine.computeRank(4));
        assertEquals("B", ComboEngine.computeRank(7));
        assertEquals("A", ComboEngine.computeRank(12));
        assertEquals("S", ComboEngine.computeRank(16));
        assertEquals("SS", ComboEngine.computeRank(25));
        assertEquals("MIRACULOUS", ComboEngine.computeRank(35));
    }
}
