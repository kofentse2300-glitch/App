package com.abyssalvoyage.core;

/**
 * Pure deterministic ocean weather, wave, breeze, and tsunami math engine.
 * Shared verbatim between dedicated server physics and client wave shader/rendering
 * so boats, bobbers, creatures, and visual waves stay tightly synchronized.
 */
public final class OceanWeatherEngine {
    public static final double SEA_LEVEL = 63.0;
    /**
     * Exaggeration applied to the everyday wind waves so they read clearly on screen. It lives in the shared
     * height function, so the drawn surface, ships, bobbers and creatures all ride exactly the same water.
     */
    public static final double WAVE_RELIEF = 1.95;
    public static final double TSUNAMI_SPEED = 0.85;
    public static final double TSUNAMI_HALF_WIDTH = 28.0;

    public enum WeatherPhase {
        CALM("Calm Seas", 0.35, 0.25),
        BREEZE("Fresh Breeze", 0.72, 0.58),
        GALE("Ocean Gale", 1.35, 0.92),
        SQUALL("Abyssal Squall", 2.15, 1.30);

        public final String displayName;
        public final double waveAmplitude;
        public final double windStrength;

        WeatherPhase(String displayName, double waveAmplitude, double windStrength) {
            this.displayName = displayName;
            this.waveAmplitude = waveAmplitude;
            this.windStrength = windStrength;
        }
    }

    public static final class WeatherState {
        public final long gameTime;
        public final double windAngleRad;
        public final double windStrength;
        public final double waveIntensity;
        public final WeatherPhase phase;
        public final boolean tsunamiActive;
        public final double tsunamiOriginX;
        public final double tsunamiOriginZ;
        public final double tsunamiDirX;
        public final double tsunamiDirZ;
        public final long tsunamiStartTick;
        public final double tsunamiHeight;
        public final int tsunamiDurationTicks;

        public WeatherState(
                long gameTime,
                double windAngleRad,
                double windStrength,
                double waveIntensity,
                WeatherPhase phase,
                boolean tsunamiActive,
                double tsunamiOriginX,
                double tsunamiOriginZ,
                double tsunamiDirX,
                double tsunamiDirZ,
                long tsunamiStartTick,
                double tsunamiHeight,
                int tsunamiDurationTicks
        ) {
            this.gameTime = gameTime;
            this.windAngleRad = windAngleRad;
            this.windStrength = Math.max(0.05, Math.min(2.0, windStrength));
            this.waveIntensity = Math.max(0.15, Math.min(4.0, waveIntensity));
            this.phase = phase == null ? WeatherPhase.BREEZE : phase;
            this.tsunamiActive = tsunamiActive;
            this.tsunamiOriginX = tsunamiOriginX;
            this.tsunamiOriginZ = tsunamiOriginZ;
            double len = Math.hypot(tsunamiDirX, tsunamiDirZ);
            if (len < 1e-6) {
                this.tsunamiDirX = 1.0;
                this.tsunamiDirZ = 0.0;
            } else {
                this.tsunamiDirX = tsunamiDirX / len;
                this.tsunamiDirZ = tsunamiDirZ / len;
            }
            this.tsunamiStartTick = tsunamiStartTick;
            this.tsunamiHeight = Math.max(0.0, Math.min(28.0, tsunamiHeight));
            this.tsunamiDurationTicks = Math.max(100, tsunamiDurationTicks);
        }

        public double windDirX() {
            return Math.cos(windAngleRad);
        }

        public double windDirZ() {
            return Math.sin(windAngleRad);
        }

        public double tsunamiFrontDistance(double timeTicks) {
            return Math.max(0.0, (timeTicks - tsunamiStartTick) * TSUNAMI_SPEED);
        }

        public boolean isTsunamiLive(double timeTicks) {
            if (!tsunamiActive) return false;
            double elapsed = timeTicks - tsunamiStartTick;
            return elapsed >= 0 && elapsed <= tsunamiDurationTicks;
        }
    }

    private OceanWeatherEngine() {}

    public static WeatherPhase phaseAtTick(long gameTime) {
        long cycle = Math.floorMod(gameTime, 24000L);
        if (cycle < 7000L) return WeatherPhase.CALM;
        if (cycle < 15000L) return WeatherPhase.BREEZE;
        if (cycle < 20500L) return WeatherPhase.GALE;
        return WeatherPhase.SQUALL;
    }

    public static double smoothWindAngle(long gameTime) {
        return (gameTime * 0.00045) + Math.sin(gameTime * 0.00017) * 1.15;
    }

    public static double sampleWaveHeight(double worldX, double worldZ, double timeTicks, WeatherState state) {
        if (state == null) {
            return SEA_LEVEL;
        }
        double t = timeTicks * 0.05;
        double amp = state.waveIntensity;
        double wx = state.windDirX();
        double wz = state.windDirZ();
        double cx = -wz;
        double cz = wx;

        double p1 = (worldX * wx + worldZ * wz) * 0.145 - t * (1.25 + state.windStrength * 0.45);
        double w1 = Math.sin(p1) * 0.62 + 0.16 * Math.sin(2.0 * p1);

        double p2 = (worldX * (wx * 0.7 + cx * 0.71) + worldZ * (wz * 0.7 + cz * 0.71)) * 0.24 - t * 1.75;
        double w2 = Math.sin(p2) * 0.31;

        double p3 = (worldX * cx + worldZ * cz) * 0.37 + t * 2.35;
        double w3 = Math.cos(p3) * 0.16;

        double p4 = (worldX * -0.42 + worldZ * 0.91) * 0.52 - t * 3.10;
        double w4 = Math.sin(p4) * (0.08 * state.windStrength);

        double baseWave = (w1 + w2 + w3 + w4) * amp * WAVE_RELIEF;
        double tsunami = sampleTsunamiLift(worldX, worldZ, timeTicks, state);
        return SEA_LEVEL + baseWave + tsunami;
    }

    public static double sampleTsunamiLift(double worldX, double worldZ, double timeTicks, WeatherState state) {
        if (state == null || !state.isTsunamiLive(timeTicks)) {
            return 0.0;
        }
        double frontDist = state.tsunamiFrontDistance(timeTicks);
        double along = (worldX - state.tsunamiOriginX) * state.tsunamiDirX
                + (worldZ - state.tsunamiOriginZ) * state.tsunamiDirZ;
        double delta = along - frontDist;
        if (Math.abs(delta) > TSUNAMI_HALF_WIDTH * 2.2) {
            return 0.0;
        }
        double sigma = delta > 0 ? (TSUNAMI_HALF_WIDTH * 0.55) : (TSUNAMI_HALF_WIDTH * 1.15);
        double gaussian = Math.exp(-(delta * delta) / (2.0 * sigma * sigma));

        double elapsed = timeTicks - state.tsunamiStartTick;
        double progress = elapsed / state.tsunamiDurationTicks;
        double envelope = Math.min(1.0, progress / 0.12) * Math.min(1.0, (1.0 - progress) / 0.18);
        envelope = Math.max(0.0, envelope);

        double drawdown = 0.0;
        if (delta > 0 && delta < TSUNAMI_HALF_WIDTH * 2.0) {
            double dNorm = (delta - TSUNAMI_HALF_WIDTH * 0.95) / (TSUNAMI_HALF_WIDTH * 0.55);
            drawdown = -0.22 * state.tsunamiHeight * Math.exp(-(dNorm * dNorm));
        }
        return (state.tsunamiHeight * gaussian + drawdown) * envelope;
    }

    public static double[] sampleWaveSlope(double worldX, double worldZ, double timeTicks, WeatherState state) {
        double eps = 0.75;
        double hxp = sampleWaveHeight(worldX + eps, worldZ, timeTicks, state);
        double hxm = sampleWaveHeight(worldX - eps, worldZ, timeTicks, state);
        double hzp = sampleWaveHeight(worldX, worldZ + eps, timeTicks, state);
        double hzm = sampleWaveHeight(worldX, worldZ - eps, timeTicks, state);
        return new double[]{(hxp - hxm) / (2.0 * eps), (hzp - hzm) / (2.0 * eps)};
    }

    public static double distanceToTsunamiFront(double worldX, double worldZ, double timeTicks, WeatherState state) {
        if (state == null || !state.isTsunamiLive(timeTicks)) {
            return Double.POSITIVE_INFINITY;
        }
        double frontDist = state.tsunamiFrontDistance(timeTicks);
        double along = (worldX - state.tsunamiOriginX) * state.tsunamiDirX
                + (worldZ - state.tsunamiOriginZ) * state.tsunamiDirZ;
        return along - frontDist;
    }

    public static String compassCardinal(double angleRad) {
        String[] dirs = {"E", "SE", "S", "SW", "W", "NW", "N", "NE"};
        double deg = Math.toDegrees(angleRad) % 360.0;
        if (deg < 0) deg += 360.0;
        int idx = (int) Math.round(deg / 45.0) % 8;
        return dirs[idx];
    }
}
