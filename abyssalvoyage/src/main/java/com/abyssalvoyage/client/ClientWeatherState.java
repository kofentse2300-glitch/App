package com.abyssalvoyage.client;

import com.abyssalvoyage.core.OceanWeatherEngine;

public final class ClientWeatherState {
    private static OceanWeatherEngine.WeatherState current = new OceanWeatherEngine.WeatherState(
            0L, 0.0, 0.55, 0.7, OceanWeatherEngine.WeatherPhase.BREEZE,
            false, 0, 0, 1, 0, 0, 0, 600
    );

    private ClientWeatherState() {}

    public static OceanWeatherEngine.WeatherState get() {
        return current;
    }

    public static void update(OceanWeatherEngine.WeatherState next) {
        if (next != null) {
            current = next;
        }
    }
}
