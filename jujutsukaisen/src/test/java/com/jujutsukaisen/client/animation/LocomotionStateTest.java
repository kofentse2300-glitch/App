package com.jujutsukaisen.client.animation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LocomotionStateTest {

    @Test
    void transitionsSmoothlyBetweenIdleWalkSprint() {
        LocomotionState.Tracker tracker = new LocomotionState.Tracker();

        assertEquals(LocomotionState.IDLE, tracker.update(true, false, 0.0, 0.0, false, false, false, false, false));
        assertEquals(LocomotionState.WALK, tracker.update(true, false, 0.09, 0.0, false, false, false, false, false));
        assertEquals(LocomotionState.SPRINT, tracker.update(true, true, 0.22, 0.0, false, false, false, false, false));
        assertEquals(LocomotionState.IDLE, tracker.update(true, false, 0.0, 0.0, false, false, false, false, false));
    }

    @Test
    void jumpFallAndCushionedLandRecoveryTriggerCorrectly() {
        LocomotionState.Tracker tracker = new LocomotionState.Tracker();

        assertEquals(LocomotionState.JUMP, tracker.update(false, false, 0.1, 0.42, false, false, false, false, false));
        assertEquals(LocomotionState.FALL, tracker.update(false, false, 0.1, -0.55, false, false, false, false, false));
        // Touching ground after high fall speed triggers LAND recovery hold
        assertEquals(LocomotionState.LAND, tracker.update(true, false, 0.0, 0.0, false, false, false, false, false));
        assertTrue(tracker.getLandRecoveryTicks() > 0);

        for (int i = 0; i < LocomotionState.LAND_RECOVERY_TICKS; i++) {
            tracker.update(true, false, 0.0, 0.0, false, false, false, false, false);
        }
        assertEquals(LocomotionState.IDLE, tracker.getCurrent());
    }

    @Test
    void cutsceneWaterAndFlightYieldLocomotionLayer() {
        LocomotionState.Tracker tracker = new LocomotionState.Tracker();
        assertEquals(LocomotionState.NONE, tracker.update(true, false, 0.1, 0.0, false, false, false, false, true));
        assertEquals(LocomotionState.NONE, tracker.update(false, false, 0.1, 0.0, true, false, false, false, false));
        assertEquals(LocomotionState.NONE, tracker.update(false, false, 0.1, 0.0, false, true, false, false, false));
    }
}
