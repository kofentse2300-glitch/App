package com.abyssalvoyage.core;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ShipPhysicsEngineTest {
    private ShipPhysicsEngine.HullStats makeWoodenShip(int halfX, int halfZ, double sailArea) {
        List<ShipPhysicsEngine.BlockMassProperties> blocks = new ArrayList<>();
        for (int x = -halfX; x <= halfX; x++) {
            for (int z = -halfZ; z <= halfZ; z++) {
                blocks.add(new ShipPhysicsEngine.BlockMassProperties(x, 0, z, 460.0, 0.0, 5.0));
            }
        }
        if (sailArea > 0) {
            blocks.add(new ShipPhysicsEngine.BlockMassProperties(0, 2, 0, 220.0, sailArea, 2.0));
        }
        return ShipPhysicsEngine.computeHullStats(blocks);
    }

    @Test
    void sailsIncreaseTopSpeedAndSmallAndLargeShipsBothFloat() {
        var small = makeWoodenShip(1, 1, 0);
        var largeWithSails = makeWoodenShip(3, 5, 8.0);
        assertTrue(largeWithSails.totalMass > small.totalMass);
        assertTrue(largeWithSails.maxSpeed > small.maxSpeed);

        var st = new OceanWeatherEngine.WeatherState(0, 0, 0.7, 0.6,
                OceanWeatherEngine.WeatherPhase.BREEZE, false, 0, 0, 1, 0, 0, 0, 600);
        var ship = new ShipPhysicsEngine.ShipMotionState();
        ship.y = OceanWeatherEngine.SEA_LEVEL - 0.5;
        for (int i = 0; i < 80; i++) {
            ShipPhysicsEngine.step(ship, largeWithSails, new ShipPhysicsEngine.ControlInput(1f, 0f), st, i, 1.0);
        }
        assertTrue(ship.inWater);
        assertTrue(ship.y > OceanWeatherEngine.SEA_LEVEL - 3.0 && ship.y < OceanWeatherEngine.SEA_LEVEL + 4.0);
    }

    @Test
    void krakenSlamCanRollAndCapsizeSmallRaft() {
        var raft = makeWoodenShip(1, 1, 0);
        var st = new OceanWeatherEngine.WeatherState(0, 0, 0.5, 0.8,
                OceanWeatherEngine.WeatherPhase.GALE, false, 0, 0, 1, 0, 0, 0, 600);
        var ship = new ShipPhysicsEngine.ShipMotionState();
        ship.y = OceanWeatherEngine.SEA_LEVEL;
        ShipPhysicsEngine.applyKrakenRollImpulse(ship, raft, 1f, 38f);
        float maxRoll = 0f;
        for (int i = 0; i < 25; i++) {
            ShipPhysicsEngine.step(ship, raft, new ShipPhysicsEngine.ControlInput(0, 0), st, i, 1.0);
            maxRoll = Math.max(maxRoll, Math.abs(ship.rollDeg));
        }
        assertTrue(maxRoll > 45.0f || ship.capsized, "Expected strong roll/capsize after kraken slam, maxRoll=" + maxRoll);
    }

    private ShipPhysicsEngine.HullStats makeDeckedShip(int halfX, int halfZ) {
        List<ShipPhysicsEngine.BlockMassProperties> blocks = new ArrayList<>();
        for (int x = -halfX; x <= halfX; x++) {
            for (int z = -halfZ; z <= halfZ; z++) {
                blocks.add(new ShipPhysicsEngine.BlockMassProperties(x, 0, z, 460.0, 0.0, 5.0));
                if (Math.abs(x) == halfX || Math.abs(z) == halfZ) {
                    blocks.add(new ShipPhysicsEngine.BlockMassProperties(x, 1, z, 460.0, 0.0, 5.0));
                }
            }
        }
        return ShipPhysicsEngine.computeHullStats(blocks);
    }

    private OceanWeatherEngine.WeatherState weather(OceanWeatherEngine.WeatherPhase phase, boolean tsunami) {
        return new OceanWeatherEngine.WeatherState(0, 0.4, phase.windStrength, phase.waveAmplitude,
                phase, tsunami, 0, 0, 1, 0, 200, 14.0, 900);
    }

    @Test
    void samplePointsFollowTheRealFootprintAndKeepWeightsNormalised() {
        List<ShipPhysicsEngine.BlockMassProperties> lShape = new ArrayList<>();
        for (int x = 0; x < 6; x++) lShape.add(new ShipPhysicsEngine.BlockMassProperties(x, 0, 0, 460, 0, 5));
        for (int z = 1; z < 6; z++) lShape.add(new ShipPhysicsEngine.BlockMassProperties(0, 0, z, 460, 0, 5));
        var hull = ShipPhysicsEngine.computeHullStats(lShape);
        assertEquals(11, hull.buoyancyPoints.size());

        var big = makeDeckedShip(7, 20);
        assertTrue(big.buoyancyPoints.size() <= ShipPhysicsEngine.MAX_SAMPLE_POINTS);
        double sum = 0;
        for (double[] p : big.buoyancyPoints) sum += p[3];
        assertEquals(1.0, sum, 1e-9);
    }

    @Test
    void biggerShipsHaveLongerNaturalPeriodsAndFollowShortWavesLess() {
        var raft = makeDeckedShip(1, 1);
        var galleon = makeDeckedShip(7, 20);
        assertTrue(raft.rollOmega > galleon.rollOmega);
        assertTrue(raft.pitchOmega > galleon.pitchOmega);
        assertTrue(raft.heaveOmega > galleon.heaveOmega);

        var st = weather(OceanWeatherEngine.WeatherPhase.GALE, false);
        float raftPitch = maxPitchAfterSettling(raft, st);
        float galleonPitch = maxPitchAfterSettling(galleon, st);
        assertTrue(raftPitch > galleonPitch * 3f,
                "raft should pitch far more than a galleon in a gale: " + raftPitch + " vs " + galleonPitch);
    }

    private float maxPitchAfterSettling(ShipPhysicsEngine.HullStats hull, OceanWeatherEngine.WeatherState st) {
        var ship = new ShipPhysicsEngine.ShipMotionState();
        ship.y = OceanWeatherEngine.SEA_LEVEL - 0.5;
        float maxPitch = 0f;
        for (int i = 0; i < 900; i++) {
            ShipPhysicsEngine.step(ship, hull, new ShipPhysicsEngine.ControlInput(0, 0), st, i, 1.0);
            if (i > 200) maxPitch = Math.max(maxPitch, Math.abs(ship.pitchDeg));
        }
        return maxPitch;
    }

    @Test
    void krakenSlamFlipsARaftButOnlyHeelsAGalleon() {
        var calm = weather(OceanWeatherEngine.WeatherPhase.CALM, false);

        var raft = makeDeckedShip(1, 1);
        var raftState = new ShipPhysicsEngine.ShipMotionState();
        raftState.y = OceanWeatherEngine.SEA_LEVEL;
        ShipPhysicsEngine.applyKrakenRollImpulse(raftState, raft, 1f, 26f);
        for (int i = 0; i < 200; i++) {
            ShipPhysicsEngine.step(raftState, raft, new ShipPhysicsEngine.ControlInput(0, 0), calm, i, 1.0);
        }
        assertTrue(raftState.capsized, "a kraken slam should flip a small raft");

        var galleon = makeDeckedShip(7, 20);
        var galleonState = new ShipPhysicsEngine.ShipMotionState();
        galleonState.y = OceanWeatherEngine.SEA_LEVEL;
        ShipPhysicsEngine.applyKrakenRollImpulse(galleonState, galleon, 1f, 26f);
        float maxRoll = 0f;
        for (int i = 0; i < 200; i++) {
            ShipPhysicsEngine.step(galleonState, galleon, new ShipPhysicsEngine.ControlInput(0, 0), calm, i, 1.0);
            maxRoll = Math.max(maxRoll, Math.abs(galleonState.rollDeg));
        }
        assertFalse(galleonState.capsized, "one slam must not flip a galleon");
        assertTrue(maxRoll > 8f, "but it should still visibly heel, maxRoll=" + maxRoll);
    }

    @Test
    void shipsRideTheSameWaterTheOceanIsDrawnWith() {
        var st = weather(OceanWeatherEngine.WeatherPhase.BREEZE, false);
        var skiff = makeDeckedShip(2, 4);
        var ship = new ShipPhysicsEngine.ShipMotionState();
        ship.y = OceanWeatherEngine.SEA_LEVEL - 0.5;
        double worstGap = 0;
        for (int i = 0; i < 800; i++) {
            ShipPhysicsEngine.step(ship, skiff, new ShipPhysicsEngine.ControlInput(0, 0), st, i, 1.0);
            double water = OceanWeatherEngine.sampleWaveHeight(ship.x, ship.z, i, st);
            if (i > 200) worstGap = Math.max(worstGap, Math.abs(ship.y - (water - skiff.restDraft())));
        }
        assertTrue(worstGap < 2.0, "hull drifted away from the visible water by " + worstGap);
        assertTrue(ship.inWater);
        assertFalse(Double.isNaN(ship.y) || Double.isNaN(ship.rollDeg) || Double.isNaN(ship.pitchDeg));
    }

    @Test
    void tsunamiCrestCarriesShipsAlongItsTravelDirection() {
        var st = weather(OceanWeatherEngine.WeatherPhase.GALE, true);
        var noTsunami = weather(OceanWeatherEngine.WeatherPhase.GALE, false);
        double front = st.tsunamiFrontDistance(400);
        assertTrue(ShipPhysicsEngine.tsunamiCarryFraction(front, 0, 400, st) > 0.9);
        assertEquals(0.0, ShipPhysicsEngine.tsunamiCarryFraction(front + 300, 0, 400, st), 1e-9);

        var raft = makeDeckedShip(1, 1);
        var hit = new ShipPhysicsEngine.ShipMotionState();
        var control = new ShipPhysicsEngine.ShipMotionState();
        hit.x = control.x = front;
        hit.y = control.y = OceanWeatherEngine.SEA_LEVEL + 12.0;
        double peak = hit.y;
        for (int i = 400; i < 480; i++) {
            ShipPhysicsEngine.step(hit, raft, new ShipPhysicsEngine.ControlInput(0, 0), st, i, 1.0);
            ShipPhysicsEngine.step(control, raft, new ShipPhysicsEngine.ControlInput(0, 0), noTsunami, i, 1.0);
            peak = Math.max(peak, hit.y);
        }
        assertTrue(hit.x - control.x > 1.0, "tsunami should shove the raft forward, gap=" + (hit.x - control.x));
        assertTrue(peak > OceanWeatherEngine.SEA_LEVEL + 8.0, "ship should ride high on the crest, peak=" + peak);
        assertFalse(Double.isNaN(hit.y));
    }
}
