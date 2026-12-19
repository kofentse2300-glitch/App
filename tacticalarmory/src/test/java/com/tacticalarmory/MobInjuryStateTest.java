package com.tacticalarmory;

import com.tacticalarmory.injury.HitZone;
import com.tacticalarmory.injury.MobInjuryState;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class MobInjuryStateTest {
    @Test
    void legsProgressFromLimpingToCrawling() {
        MobInjuryState s = new MobInjuryState();
        assertFalse(s.isLimping());
        assertFalse(s.isCrawling());
        s.applyHit(HitZone.LEFT_LEG, false);
        assertTrue(s.isLimping());
        assertFalse(s.isCrawling());
        assertTrue(s.movementSpeedMultiplier() < 0.7F);
        s.applyHit(HitZone.RIGHT_LEG, false);
        assertFalse(s.isLimping());
        assertTrue(s.isCrawling());
        assertTrue(s.movementSpeedMultiplier() < 0.35F);
    }

    @Test
    void armShotDropsBowAndBothArmsDisableMelee() {
        MobInjuryState s = new MobInjuryState();
        assertTrue(s.applyHit(HitZone.RIGHT_ARM, true));
        assertFalse(s.applyHit(HitZone.LEFT_ARM, true));
        assertFalse(s.canUseMeleeAttack());
        assertEquals(0.0F, s.meleeDamageScale());
    }

    @Test
    void chestShotTriggersBleedOutAndLocksMovement() {
        MobInjuryState s = new MobInjuryState();
        s.applyHit(HitZone.CHEST, false);
        assertTrue(s.chestWounded);
        assertEquals(0.0F, s.movementSpeedMultiplier());
        assertFalse(s.canUseMeleeAttack());
        int bleedTicks = 0;
        for (int i = 0; i < 180; i++) {
            if (s.tick()) bleedTicks++;
        }
        assertTrue(bleedTicks >= 5);
    }
}
