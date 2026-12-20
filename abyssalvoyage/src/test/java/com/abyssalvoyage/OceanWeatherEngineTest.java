package com.abyssalvoyage.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OceanWeatherEngineTest {
    @Test
    void waveHeightStaysBoundedAroundSeaLevelWithoutTsunami() {
        var st = new OceanWeatherEngine.WeatherState(
                1000, 0.4, 0.6, 0.8, OceanWeatherEngine.WeatherPhase.BREEZE,
                false, 0, 0, 1, 0, 0, 0, 600
        );
        for (int x = -60; x <= 60; x += 15) {
            double h = OceanWeatherEngine.sampleWaveHeight(x, x * 0.5, 1000.0, st);
            assertTrue(h > OceanWeatherEngine.SEA_LEVEL - 4.0 && h < OceanWeatherEngine.SEA_LEVEL + 4.0);
        }
    }

    @Test
    void tsunamiRaisesToweringCrestAtMovingFront() {
        var st = new OceanWeatherEngine.WeatherState(
                1000, 0.0, 1.4, 1.8, OceanWeatherEngine.WeatherPhase.SQUALL,
                true, 0, 0, 1, 0, 1000, 14.0, 700
        );
        double frontX = st.tsunamiFrontDistance(1180);
        double liftAtFront = OceanWeatherEngine.sampleTsunamiLift(frontX, 0, 1180, st);
        double liftFarAway = OceanWeatherEngine.sampleTsunamiLift(frontX + 200, 0, 1180, st);
        assertTrue(liftAtFront > 9.0, "Expected tall tsunami crest, got " + liftAtFront);
        assertEquals(0.0, liftFarAway, 1e-6);
    }

    @Test
    void windCompassMapsCardinals() {
        assertEquals("E", OceanWeatherEngine.compassCardinal(0));
        assertEquals("S", OceanWeatherEngine.compassCardinal(Math.PI / 2));
        assertEquals("W", OceanWeatherEngine.compassCardinal(Math.PI));
        assertEquals("N", OceanWeatherEngine.compassCardinal(-Math.PI / 2));
    }
}
