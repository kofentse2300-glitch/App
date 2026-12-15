package com.tidalwave.surfmod.physics;

/**
 * Pure-math Gerstner (trochoidal) wave solver with a travelling, peeling barrel pocket.
 * Contains no Minecraft classes so it can be unit tested on its own; world lookups live in
 * {@link OceanSurface}.
 *
 * Coordinates: x/z are the block-space "rest" position of a water particle. The surface point
 * actually sits at (x + dispX, dispY, z + dispZ) relative to the local water level.
 */
public final class WaveSimulationEngine {

    public record WaveSample(
            double dispX,
            double dispY,
            double dispZ,
            double normalX,
            double normalY,
            double normalZ,
            double orbitalVx,   // metres per second
            double orbitalVy,
            double orbitalVz,
            double foamFactor,
            boolean inBarrelZone,
            double lift         // constant part of dispY (swell base lift), exposed for terrain waves
    ) {}

    private static final double BARREL_SIGMA = 2.6;      // metres, width of the curling section
    private static final double BARREL_CREST_SHIFT = 0.5; // pocket sits slightly ahead of the crest
    private static final double BARREL_SECTION_LENGTH = 40.0;
    private static final double BARREL_PEEL_SPEED = 3.0;  // blocks/s the pocket runs along the crest
    private static final double LIP_REACH = 1.2;

    public static double toSeconds(long gameTime, float partialTick) {
        return (gameTime + partialTick) / 20.0;
    }

    public static WaveSample sampleWave(double x, double z, double timeSeconds, double shoalingMult) {
        double dispX = 0.0, dispY = 0.0, dispZ = 0.0;

        double dXdX = 1.0, dYdX = 0.0, dZdX = 0.0;
        double dXdZ = 0.0, dYdZ = 0.0, dZdZ = 1.0;

        double orbVx = 0.0, orbVy = 0.0, orbVz = 0.0;

        double wind = WaveSpectrumConfig.DEFAULT_WIND_SPEED;
        double t = timeSeconds * wind;
        double heightScale = WaveSpectrumConfig.DEFAULT_SWELL_HEIGHT * shoalingMult;
        double steepScale = WaveSpectrumConfig.DEFAULT_STEEPNESS;

        WaveSpectrumConfig.Octave[] octaves = WaveSpectrumConfig.OCEAN_OCTAVES;
        double ampSum = 0.0;
        for (WaveSpectrumConfig.Octave oct : octaves) {
            double k = (2.0 * Math.PI) / oct.wavelength();
            double c = Math.sqrt(WaveSpectrumConfig.GRAVITY / k) * oct.speedMult();
            double amp = oct.amplitude() * heightScale;
            ampSum += amp;
            // q * k * amp summed over octaves stays below 1, so the surface never loops over itself
            double q = Math.min(0.95, oct.steepness() * steepScale) / (k * amp * octaves.length + 1e-4);

            double phase = k * (oct.dirX() * x + oct.dirZ() * z - c * t);
            double cosP = Math.cos(phase);
            double sinP = Math.sin(phase);

            dispX += q * amp * oct.dirX() * cosP;
            dispY += amp * sinP;
            dispZ += q * amp * oct.dirZ() * cosP;

            double wa = k * amp;
            dXdX -= q * oct.dirX() * oct.dirX() * wa * sinP;
            dZdX -= q * oct.dirX() * oct.dirZ() * wa * sinP;
            dYdX += oct.dirX() * wa * cosP;

            dXdZ -= q * oct.dirX() * oct.dirZ() * wa * sinP;
            dZdZ -= q * oct.dirZ() * oct.dirZ() * wa * sinP;
            dYdZ += oct.dirZ() * wa * cosP;

            // time derivative of the displacement above (water particle velocity), blocks per second
            double omega = k * c * wind;
            orbVx += q * amp * oct.dirX() * omega * sinP;
            orbVy += -amp * omega * cosP;
            orbVz += q * amp * oct.dirZ() * omega * sinP;
        }

        // Constant lift so the swell rides above vanilla water instead of dipping under it
        double lift = WaveSpectrumConfig.BASE_LIFT_FRACTION * ampSum;
        dispY += lift;

        // ---- Barrel pocket: tied to the crest of the dominant octave -------------------------
        WaveSpectrumConfig.Octave o0 = octaves[0];
        double k0 = (2.0 * Math.PI) / o0.wavelength();
        double c0 = Math.sqrt(WaveSpectrumConfig.GRAVITY / k0) * o0.speedMult();
        double phase0 = k0 * (o0.dirX() * x + o0.dirZ() * z - c0 * t);
        // metres ahead (+) or behind (-) the crest, measured along the travel direction
        double u = wrapPi(phase0 - Math.PI / 2.0) / k0;
        double gu = u - BARREL_CREST_SHIFT;
        double gaussian = Math.exp(-(gu * gu) / (2.0 * BARREL_SIGMA * BARREL_SIGMA));

        // the pocket peels sideways along the crest line
        double along = -o0.dirZ() * x + o0.dirX() * z;
        double alongArg = 2.0 * Math.PI * (along - BARREL_PEEL_SPEED * timeSeconds) / BARREL_SECTION_LENGTH;
        double sec = 0.5 + 0.5 * Math.cos(alongArg);
        double section = smoothstep(0.35, 1.0, sec);
        double dSection_dAlong = smoothstepSlope(0.35, 1.0, sec)
                * (-0.5 * Math.sin(alongArg) * 2.0 * Math.PI / BARREL_SECTION_LENGTH);

        double curlBase = WaveSpectrumConfig.DEFAULT_BARREL_CURL * gaussian * Math.min(1.25, shoalingMult);
        double curl = curlBase * section;

        double liftScale = heightScale * 1.1;
        double barrelLift = curl * liftScale;
        double v = (u + 0.5 * BARREL_SIGMA) / (2.4 * BARREL_SIGMA);
        boolean onLip = v > 0.0 && v < 1.0;
        double lipShape = onLip ? Math.sin(Math.PI * v) : 0.0;
        double lipDisp = curl * LIP_REACH * lipShape;

        dispY += barrelLift;
        dispX += o0.dirX() * lipDisp;
        dispZ += o0.dirZ() * lipDisp;

        // u grows along (dirX, dirZ); "along" grows along (-dirZ, dirX)
        double dLift_du = barrelLift * (-gu / (BARREL_SIGMA * BARREL_SIGMA));
        double dLift_dAlong = curlBase * dSection_dAlong * liftScale;
        dYdX += o0.dirX() * dLift_du - o0.dirZ() * dLift_dAlong;
        dYdZ += o0.dirZ() * dLift_du + o0.dirX() * dLift_dAlong;

        double dLip_du = onLip ? curl * LIP_REACH * Math.cos(Math.PI * v) * Math.PI / (2.4 * BARREL_SIGMA) : 0.0;
        double dLip_dAlong = curlBase * dSection_dAlong * LIP_REACH * lipShape;
        // lip displacement is lipDisp * (dirX, dirZ); differentiate it with respect to x and z
        double dLip_dx = o0.dirX() * dLip_du - o0.dirZ() * dLip_dAlong;
        double dLip_dz = o0.dirZ() * dLip_du + o0.dirX() * dLip_dAlong;
        dXdX += o0.dirX() * dLip_dx;
        dZdX += o0.dirZ() * dLip_dx;
        dXdZ += o0.dirX() * dLip_dz;
        dZdZ += o0.dirZ() * dLip_dz;

        // ---- Surface normal from the two tangents --------------------------------------------
        double nxRaw = dYdZ * dZdX - dZdZ * dYdX;
        double nyRaw = dZdZ * dXdX - dXdZ * dZdX;
        double nzRaw = dXdZ * dYdX - dYdZ * dXdX;
        double nLen = Math.sqrt(nxRaw * nxRaw + nyRaw * nyRaw + nzRaw * nzRaw);
        if (nLen < 1e-6) nLen = 1.0;

        double sign = nyRaw < 0 ? -1.0 : 1.0;
        double nx = (nxRaw / nLen) * sign;
        double ny = (nyRaw / nLen) * sign;
        double nz = (nzRaw / nLen) * sign;

        double slope = 1.0 - ny;
        double foam = Math.min(1.0, Math.max(0.0, slope * 2.2 + curl * 0.85));
        boolean inBarrel = curl > 0.4 && u > 0.2 * BARREL_SIGMA && u < 1.9 * BARREL_SIGMA;

        return new WaveSample(dispX, dispY, dispZ, nx, ny, nz, orbVx, orbVy, orbVz, foam, inBarrel, lift);
    }

    private static double wrapPi(double a) {
        double r = (a + Math.PI) % (2.0 * Math.PI);
        if (r < 0) r += 2.0 * Math.PI;
        return r - Math.PI;
    }

    private static double smoothstepSlope(double e0, double e1, double v) {
        double t = (v - e0) / (e1 - e0);
        if (t <= 0.0 || t >= 1.0) return 0.0;
        return 6.0 * t * (1.0 - t) / (e1 - e0);
    }

    private static double smoothstep(double e0, double e1, double v) {
        double t = Math.max(0.0, Math.min(1.0, (v - e0) / (e1 - e0)));
        return t * t * (3.0 - 2.0 * t);
    }

    private WaveSimulationEngine() {}
}
