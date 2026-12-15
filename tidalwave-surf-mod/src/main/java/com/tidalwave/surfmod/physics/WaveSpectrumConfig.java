package com.tidalwave.surfmod.physics;

/** Tunable constants for the ocean swell. All lengths are in blocks (metres), time in seconds. */
public final class WaveSpectrumConfig {
    public static final double GRAVITY = 9.81;
    public static final double WATER_DENSITY = 1025.0;
    public static final double TICK_SECONDS = 0.05;

    /** Overall swell scale. Sum of the four octaves is roughly +-1.6 blocks at this value. */
    public static final double DEFAULT_SWELL_HEIGHT = 0.9;
    public static final double DEFAULT_STEEPNESS = 0.72;
    public static final double DEFAULT_BARREL_CURL = 0.78;
    public static final double DEFAULT_FLUID_DRAG = 0.24;
    public static final double DEFAULT_WIND_SPEED = 1.15;

    /**
     * Fraction of the summed swell amplitude the whole surface is lifted by, so the swell mesh
     * always sits at or above vanilla water and troughs are not hidden underneath it.
     */
    public static final double BASE_LIFT_FRACTION = 0.8;

    // 4-octave directional Gerstner wave spectrum
    public static final Octave[] OCEAN_OCTAVES = new Octave[] {
            new Octave(0.94, 0.34, 1.00, 26.0, 0.62, 1.00),
            new Octave(0.86, -0.51, 0.42, 14.5, 0.48, 1.15),
            new Octave(0.98, -0.18, 0.22, 7.8, 0.36, 1.32),
            new Octave(0.65, 0.76, 0.11, 4.2, 0.26, 1.48)
    };

    public record Octave(double dirX, double dirZ, double amplitude, double wavelength, double steepness, double speedMult) {}

    private WaveSpectrumConfig() {}
}
