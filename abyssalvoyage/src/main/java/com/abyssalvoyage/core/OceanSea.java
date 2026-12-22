package com.abyssalvoyage.core;

import com.abyssalvoyage.ship.phys.ShipBody;

/**
 * Adapts the shared {@link OceanWeatherEngine} wave function to the ship physics {@link ShipBody.Sea}.
 * The very same function drives the drawn surface, so ships float on exactly the water the player sees.
 */
public final class OceanSea implements ShipBody.Sea {
    private OceanWeatherEngine.WeatherState state;
    private double timeTicks;

    public OceanSea(OceanWeatherEngine.WeatherState state, double timeTicks) {
        this.state = state;
        this.timeTicks = timeTicks;
    }

    public OceanSea update(OceanWeatherEngine.WeatherState st, double ticks) {
        this.state = st;
        this.timeTicks = ticks;
        return this;
    }

    @Override
    public double surfaceY(double x, double z) {
        return OceanWeatherEngine.sampleWaveHeight(x, z, timeTicks, state);
    }

    @Override
    public void velocity(double x, double z, double[] out) {
        double h0 = OceanWeatherEngine.sampleWaveHeight(x, z, timeTicks, state);
        double h1 = OceanWeatherEngine.sampleWaveHeight(x, z, timeTicks + 1.0, state);
        double rel = h0 - OceanWeatherEngine.SEA_LEVEL;
        double orbital = 0.85 * rel;
        double tsLift = OceanWeatherEngine.sampleTsunamiLift(x, z, timeTicks, state);
        out[0] = state.windDirX() * orbital + state.tsunamiDirX * tsLift * 0.45;
        out[1] = (h1 - h0) / 0.05;
        out[2] = state.windDirZ() * orbital + state.tsunamiDirZ * tsLift * 0.45;
    }
}
