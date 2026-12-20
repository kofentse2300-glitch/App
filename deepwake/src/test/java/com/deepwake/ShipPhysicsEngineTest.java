package com.deepwake.core;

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
}
