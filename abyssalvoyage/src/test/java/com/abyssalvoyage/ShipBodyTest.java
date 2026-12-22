package com.abyssalvoyage;

import com.abyssalvoyage.core.OceanSea;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.ship.phys.ShipBody;
import com.abyssalvoyage.ship.phys.ShipGrid;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ShipBodyTest {
    static ShipGrid hull(int w, int l, int wallH, float m) {
        ShipGrid g = new ShipGrid(w, wallH + 2, l);
        for (int x = 0; x < w; x++) for (int z = 0; z < l; z++) g.set(x, 0, z, m, 1f, true);
        for (int y = 1; y <= wallH; y++)
            for (int x = 0; x < w; x++) for (int z = 0; z < l; z++)
                if (x == 0 || z == 0 || x == w - 1 || z == l - 1) g.set(x, y, z, m, 1f, true);
        g.forwardAxis = 2;
        g.finish();
        return g;
    }

    static OceanWeatherEngine.WeatherState weather(double amp) {
        return new OceanWeatherEngine.WeatherState(0, 0.6, 0.5, amp, OceanWeatherEngine.WeatherPhase.BREEZE,
                false, 0, 0, 1, 0, 0, 0, 600);
    }

    /** Runs the sim and returns the maximum tilt in degrees. */
    static double run(ShipBody b, double amp, double seconds) {
        OceanWeatherEngine.WeatherState st = weather(amp);
        OceanSea sea = new OceanSea(st, 0);
        double dt = 0.025;
        double ticks = 0, maxTilt = 0;
        for (int i = 0; i < (int) (seconds / dt); i++) {
            sea.update(st, ticks);
            if (i % 4 == 0) b.updateFlooding(sea);
            b.step(dt, sea, ShipBody.NO_TERRAIN);
            ticks += dt * 20.0;
            maxTilt = Math.max(maxTilt, b.tiltDeg());
        }
        return maxTilt;
    }

    @Test
    void woodenHullFloatsAtItsStaticWaterline() {
        ShipGrid g = hull(7, 9, 3, 0.6f);
        double wl = g.estimateWaterline();
        assertFalse(Double.isNaN(wl));
        ShipBody b = new ShipBody(g);
        assertTrue(b.placeAtEquilibrium(0, 63, 0, 0));
        run(b, 0.0, 10);
        assertEquals(63 - wl + g.cy, b.py, 0.5);
        assertTrue(b.tiltDeg() < 6.0, "tilt=" + b.tiltDeg());
    }

    @Test
    void stoneCubeSinksAndWoodCubeFloats() {
        ShipGrid stone = new ShipGrid(3, 3, 3);
        ShipGrid wood = new ShipGrid(3, 3, 3);
        for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) for (int z = 0; z < 3; z++) {
            stone.set(x, y, z, 2.4f, 1f, true);
            wood.set(x, y, z, 0.6f, 1f, true);
        }
        stone.finish(); wood.finish();
        assertTrue(Double.isNaN(stone.estimateWaterline()));
        assertFalse(Double.isNaN(wood.estimateWaterline()));
        ShipBody b = new ShipBody(stone);
        b.placeAtEquilibrium(0, 63, 0, 0);
        run(b, 0.0, 6);
        assertTrue(b.py < 55, "stone cube should sink, y=" + b.py);
    }

    @Test
    void shipRightsItselfFromAHeel() {
        ShipBody b = new ShipBody(hull(7, 9, 3, 0.6f));
        b.placeAtEquilibrium(0, 63, 0, 0);
        b.setRoll(0, 0, Math.toRadians(25));
        run(b, 0.0, 15);
        assertTrue(b.tiltDeg() < 2.0, "tilt=" + b.tiltDeg());
    }

    @Test
    void shipSurvivesRoughSeaWithoutFlooding() {
        ShipBody b = new ShipBody(hull(9, 15, 3, 0.6f));
        b.placeAtEquilibrium(0, 63, 0, 0.3);
        double tilt = run(b, 1.6, 40);
        assertTrue(tilt < 50, "tilt=" + tilt);
        assertTrue(b.floodedRatio < 0.2, "flooded=" + b.floodedRatio);
        assertTrue(b.py > 58 && b.py < 70);
    }

    @Test
    void thrustMovesAndRudderTurns() {
        ShipBody b = new ShipBody(hull(7, 9, 3, 0.6f));
        b.placeAtEquilibrium(0, 63, 0, 0);
        b.throttle = 1;
        run(b, 0.3, 20);
        assertTrue(b.speed() > 3.5, "speed=" + b.speed());
        double yaw0 = b.yaw();
        b.steer = 1;
        run(b, 0.3, 6);
        assertTrue(Math.abs(Math.toDegrees(b.yaw() - yaw0)) > 20);
    }

    @Test
    void holeInHullFloodsInterior() {
        ShipGrid g = hull(7, 9, 3, 0.6f);
        g.clear(g.idx(3, 0, 4));
        g.finish();
        ShipBody b = new ShipBody(g);
        b.placeAtEquilibrium(0, 63, 0, 0);
        run(b, 0.0, 6);
        assertTrue(b.flooded[g.idx(3, 1, 4)], "cell above the hole should be flooded");
        assertTrue(b.floodedRatio > 0.1, "flooded=" + b.floodedRatio);
    }

    @Test
    void groundedHullIsHeldByTheSeabed() {
        ShipBody b = new ShipBody(hull(7, 9, 3, 0.6f));
        b.placeAtEquilibrium(0, 63, 0, 0);
        OceanSea sea = new OceanSea(weather(0.1), 0);
        ShipBody.Terrain shoal = (x, z, y) -> 62.0;
        for (int i = 0; i < 400; i++) { b.updateFlooding(sea); b.step(0.025, sea, shoal); }
        assertTrue(b.py > 62.5 && b.py < 66, "y=" + b.py);
    }

    @Test
    void openRaftKeepsItsDeckAboveWater() {
        ShipGrid g = new ShipGrid(5, 2, 7);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 7; z++) {
            g.set(x, 0, z, 0.6f, 1f, true);
            if (x == 0 || x == 4 || z == 0 || z == 6) g.set(x, 1, z, 0.3f, 0.3f, false);
        }
        g.finish();
        assertEquals(0.4, g.estimateWaterline(), 0.05);
    }
}
