package com.jujutsukaisen.technique;

import com.jujutsukaisen.capability.AbilitySlot;
import com.jujutsukaisen.capability.CursedTechnique;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TechniqueAndPhysicsTest {

    @Test
    void bothTechniquesHaveCompleteAbilityKits() {
        AbilitySlot[] kitSlots = {
                AbilitySlot.ABILITY_R, AbilitySlot.ABILITY_Z, AbilitySlot.ABILITY_G, AbilitySlot.ABILITY_X
        };
        for (CursedTechnique tech : new CursedTechnique[]{CursedTechnique.LIMITLESS, CursedTechnique.SHRINE}) {
            for (AbilitySlot slot : kitSlots) {
                TechniqueSpec.AbilityDef def = TechniqueSpec.lookup(tech, slot);
                assertNotNull(def, "Missing spec for " + tech + " " + slot);
                assertTrue(def.ceCost() > 0.0F);
                assertTrue(def.cooldownTicks() > 0);
                assertTrue(def.range() > 0.0);
                assertFalse(def.displayName().isBlank());
            }
        }
        assertNull(TechniqueSpec.lookup(CursedTechnique.NONE, AbilitySlot.ABILITY_R));
    }

    @Test
    void bluePullMovesTargetTowardSingularity() {
        double[] vel = AbilityPhysics.computePullVelocity(0, 64, 0, 10, 64, 0, 0.9);
        assertTrue(vel[0] > 0.1, "Expected pull along +X toward singularity");
        assertTrue(Math.abs(vel[2]) < 0.001);
        double speed = Math.sqrt(vel[0] * vel[0] + vel[2] * vel[2]);
        assertTrue(speed <= 0.9001);
    }

    @Test
    void redAndFugaRepelOutwardAndZeroOutsideRadius() {
        double[] inside = AbilityPhysics.computeRepelVelocity(5, 64, 0, 0, 64, 0, 10.0, 2.0, 0.5);
        assertTrue(inside[0] > 0.5, "Expected outward push along +X");
        assertTrue(inside[1] > 0.1, "Expected upward lift");

        double[] outside = AbilityPhysics.computeRepelVelocity(20, 64, 0, 0, 64, 0, 10.0, 2.0, 0.5);
        assertEquals(0.0, outside[0], 0.0001);
        assertEquals(0.0, outside[1], 0.0001);
        assertEquals(0.0, outside[2], 0.0001);
    }

    @Test
    void segmentDistanceAndCleaveExecuteScaling() {
        assertEquals(0.0, AbilityPhysics.distanceToSegment(5, 0, 0, 0, 0, 0, 10, 0, 0), 0.001);
        assertEquals(3.0, AbilityPhysics.distanceToSegment(5, 3, 0, 0, 0, 0, 10, 0, 0), 0.001);
        assertEquals(5.0, AbilityPhysics.distanceToSegment(15, 0, 0, 0, 0, 0, 10, 0, 0), 0.001);

        float fullHp = AbilityPhysics.computeCleaveDamage(5.0F, 20.0F, 20.0F);
        float lowHp = AbilityPhysics.computeCleaveDamage(5.0F, 2.0F, 20.0F);
        assertEquals(5.0F, fullHp, 0.001F);
        assertTrue(lowHp > fullHp * 1.5F);
    }
}
