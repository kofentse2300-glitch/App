package com.abyssalvoyage.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure multi-point Archimedes buoyancy, wave-following, wind propulsion, rudder steering
 * and capsize physics engine. Works for a tiny 3-plank raft and a massive 40-block galleon:
 * <ul>
 *   <li>Buoyancy is sampled over the real footprint of the hull (up to {@link #MAX_SAMPLE_POINTS}
 *       points), so L-shaped, hollow and very long hulls all react to the water they actually sit in.</li>
 *   <li>Pitch and roll follow the best-fit plane through the water surface under the hull. Long hulls
 *       average out short waves automatically, short hulls bob on every wave.</li>
 *   <li>Heave, roll and pitch are damped springs whose natural periods grow with hull size, so rafts
 *       are lively and big ships are slow and stately.</li>
 *   <li>Stability (beam versus height and centre of mass) decides the capsize angle.</li>
 * </ul>
 */
public final class ShipPhysicsEngine {
    public static final double GRAVITY = 0.046;
    public static final int MAX_SAMPLE_POINTS = 25;

    private static final double TWO_PI = Math.PI * 2.0;
    private static final double ZETA_HEAVE = 0.45;
    private static final double ZETA_ROLL = 0.22;
    private static final double ZETA_PITCH = 0.30;

    public static final class BlockMassProperties {
        public final int lx;
        public final int ly;
        public final int lz;
        public final double density;
        public final double sailArea;
        public final double durability;

        public BlockMassProperties(int lx, int ly, int lz, double density, double sailArea, double durability) {
            this.lx = lx;
            this.ly = ly;
            this.lz = lz;
            this.density = density;
            this.sailArea = sailArea;
            this.durability = durability;
        }
    }

    public static final class HullStats {
        public final int blockCount;
        public final double totalMass;
        public final double totalBuoyancyCapacity;
        public final double totalSailArea;
        public final double maxHullHp;
        public final double comX;
        public final double comY;
        public final double comZ;
        public final double minX;
        public final double maxX;
        public final double minY;
        public final double maxY;
        public final double minZ;
        public final double maxZ;
        public final double length;
        public final double beam;
        public final double maxSpeed;
        /** Each entry is {localX, keelY, localZ, weight}; weights sum to 1. */
        public final List<double[]> buoyancyPoints;
        /** Weighted centre of the buoyancy sample points (local x / z). */
        public final double centroidX;
        public final double centroidZ;
        /** Weighted variance of the sample points around the centroid, used for the plane fit. */
        public final double varX;
        public final double varZ;
        /** Roughly beam / (height of the centre of mass above the keel); higher means more stable. */
        public final double stability;
        public final double capsizeRollDeg;
        public final double rollOmega;
        public final double pitchOmega;
        public final double heaveOmega;

        public HullStats(
                int blockCount,
                double totalMass,
                double totalBuoyancyCapacity,
                double totalSailArea,
                double maxHullHp,
                double comX, double comY, double comZ,
                double minX, double maxX, double minY, double maxY, double minZ, double maxZ,
                List<double[]> buoyancyPoints
        ) {
            this.blockCount = blockCount;
            this.totalMass = Math.max(100.0, totalMass);
            this.totalBuoyancyCapacity = Math.max(300.0, totalBuoyancyCapacity);
            this.totalSailArea = Math.max(0.0, totalSailArea);
            this.maxHullHp = Math.max(40.0, maxHullHp);
            this.comX = comX;
            this.comY = comY;
            this.comZ = comZ;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.minZ = minZ;
            this.maxZ = maxZ;
            this.length = Math.max(1.0, maxZ - minZ + 1.0);
            this.beam = Math.max(1.0, maxX - minX + 1.0);
            double sailRatio = totalSailArea / Math.max(1.0, totalMass / 450.0);
            this.maxSpeed = clamp(0.28 + sailRatio * 0.14 + Math.min(0.18, length * 0.012), 0.24, 0.78);
            this.buoyancyPoints = Collections.unmodifiableList(buoyancyPoints);

            double cx = 0.0, cz = 0.0;
            for (double[] p : buoyancyPoints) {
                cx += p[0] * p[3];
                cz += p[2] * p[3];
            }
            this.centroidX = cx;
            this.centroidZ = cz;
            double vx = 0.0, vz = 0.0;
            for (double[] p : buoyancyPoints) {
                vx += (p[0] - cx) * (p[0] - cx) * p[3];
                vz += (p[2] - cz) * (p[2] - cz) * p[3];
            }
            this.varX = vx;
            this.varZ = vz;

            double height = Math.max(1.0, maxY - minY + 1.0);
            double comHeight = Math.max(0.0, comY - minY);
            double draft = clamp(this.totalMass / this.totalBuoyancyCapacity, 0.15, 0.98);
            this.stability = clamp(0.55 * beam / (0.6 + comHeight + 0.35 * draft * height), 0.25, 3.0);
            this.capsizeRollDeg = clamp(34.0 + 22.0 * stability, 42.0, 82.0);
            this.rollOmega = TWO_PI / (34.0 + 6.5 * beam) * Math.sqrt(clamp(stability, 0.5, 2.0));
            this.pitchOmega = TWO_PI / (30.0 + 3.2 * length);
            this.heaveOmega = TWO_PI / (24.0 + 1.5 * Math.sqrt(Math.max(1, blockCount)));
        }

        public double draftRatio() {
            return clamp(totalMass / totalBuoyancyCapacity, 0.15, 0.98);
        }

        /** How deep the keel sits below the waterline at rest, in blocks. Heavier hulls sit deeper. */
        public double restDraft() {
            return 0.35 + 0.55 * draftRatio();
        }
    }

    public static final class ShipMotionState {
        public double x;
        public double y;
        public double z;
        public double vx;
        public double vy;
        public double vz;
        public float yawDeg;
        public float yawVel;
        public float pitchDeg;
        public float pitchVel;
        public float rollDeg;
        public float rollVel;
        public boolean inWater;
        public boolean capsized;
        /** 0..1 spray intensity from the last step (hull slamming into waves). */
        public double splash;
    }

    public static final class ControlInput {
        public final float throttle;
        public final float steer;

        public ControlInput(float throttle, float steer) {
            this.throttle = (float) clamp(throttle, -1.0, 1.0);
            this.steer = (float) clamp(steer, -1.0, 1.0);
        }
    }

    private ShipPhysicsEngine() {}

    public static HullStats computeHullStats(List<BlockMassProperties> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            return new HullStats(0, 450, 1000, 0, 60, 0, 0, 0, 0, 0, 0, 0, 0, 0, List.of(new double[]{0, 0, 0, 1.0}));
        }
        double mass = 0, buoy = 0, sail = 0, hp = 0;
        double sumX = 0, sumY = 0, sumZ = 0;
        double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;

        // One entry per (x, z) column: {keel y, block count}
        Map<Long, double[]> columns = new HashMap<>();

        for (BlockMassProperties b : blocks) {
            double m = Math.max(80.0, b.density);
            mass += m;
            buoy += (b.density <= 620.0 ? 1150.0 : 920.0);
            sail += Math.max(0.0, b.sailArea);
            hp += Math.max(1.5, b.durability);
            sumX += b.lx * m;
            sumY += b.ly * m;
            sumZ += b.lz * m;
            minX = Math.min(minX, b.lx);
            maxX = Math.max(maxX, b.lx);
            minY = Math.min(minY, b.ly);
            maxY = Math.max(maxY, b.ly);
            minZ = Math.min(minZ, b.lz);
            maxZ = Math.max(maxZ, b.lz);
            long key = (((long) b.lx) << 32) ^ (b.lz & 0xffffffffL);
            double[] col = columns.get(key);
            if (col == null) {
                columns.put(key, new double[]{b.ly, 1.0, b.lx, b.lz});
            } else {
                col[0] = Math.min(col[0], b.ly);
                col[1] += 1.0;
            }
        }

        double comX = sumX / mass;
        double comY = sumY / mass;
        double comZ = sumZ / mass;
        List<double[]> pts = buildSamplePoints(columns, minX, maxX, minZ, maxZ);
        return new HullStats(blocks.size(), mass, buoy, sail, 40.0 + hp * 2.5,
                comX, comY, comZ, minX, maxX, minY, maxY, minZ, maxZ, pts);
    }

    /**
     * Turns the hull footprint into at most {@link #MAX_SAMPLE_POINTS} weighted buoyancy points.
     * Small hulls get one point per column; large hulls are binned on a grid that follows their aspect ratio.
     */
    private static List<double[]> buildSamplePoints(Map<Long, double[]> columns, double minX, double maxX,
                                                    double minZ, double maxZ) {
        List<double[]> pts = new ArrayList<>();
        int cols = columns.size();
        if (cols <= MAX_SAMPLE_POINTS) {
            double w = 1.0 / cols;
            for (double[] c : columns.values()) {
                pts.add(new double[]{c[2], c[0], c[3], w});
            }
            return pts;
        }
        double spanX = maxX - minX + 1.0;
        double spanZ = maxZ - minZ + 1.0;
        int nx = (int) clamp(Math.round(Math.sqrt(MAX_SAMPLE_POINTS * spanX / spanZ)), 1, MAX_SAMPLE_POINTS);
        int nz = (int) clamp(MAX_SAMPLE_POINTS / nx, 1, MAX_SAMPLE_POINTS);
        double[][] acc = new double[nx * nz][5]; // sumX, sumZ, keelY, count, used
        for (double[] a : acc) a[2] = Double.POSITIVE_INFINITY;
        for (double[] c : columns.values()) {
            int bx = (int) clamp(Math.floor((c[2] - minX) / spanX * nx), 0, nx - 1);
            int bz = (int) clamp(Math.floor((c[3] - minZ) / spanZ * nz), 0, nz - 1);
            double[] a = acc[bz * nx + bx];
            a[0] += c[2];
            a[1] += c[3];
            a[2] = Math.min(a[2], c[0]);
            a[3] += 1.0;
        }
        for (double[] a : acc) {
            if (a[3] <= 0.0) continue;
            pts.add(new double[]{a[0] / a[3], a[2], a[1] / a[3], a[3] / cols});
        }
        return pts;
    }

    public static void step(
            ShipMotionState state,
            HullStats hull,
            ControlInput input,
            OceanWeatherEngine.WeatherState weather,
            double timeTicks,
            double dtScale
    ) {
        double dt = clamp(dtScale, 0.25, 2.0);
        double yawRad = Math.toRadians(state.yawDeg);
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        double restDraft = hull.restDraft();
        double sumDepthErr = 0.0;
        double sumWater = 0.0;
        double covX = 0.0;
        double covZ = 0.0;
        int submergedCount = 0;

        // Water surface under every sample point, then a weighted plane fit through it.
        int n = hull.buoyancyPoints.size();
        double[] water = new double[n];
        for (int i = 0; i < n; i++) {
            double[] pt = hull.buoyancyPoints.get(i);
            double wx = state.x + rightX * pt[0] + fwdX * pt[2];
            double wz = state.z + rightZ * pt[0] + fwdZ * pt[2];
            water[i] = OceanWeatherEngine.sampleWaveHeight(wx, wz, timeTicks, weather);
            sumWater += water[i] * pt[3];
        }
        for (int i = 0; i < n; i++) {
            double[] pt = hull.buoyancyPoints.get(i);
            double depth = water[i] - (state.y + pt[1]);
            if (depth > -0.4) submergedCount++;
            sumDepthErr += clamp(depth - restDraft, -2.0, 6.0) * pt[3];
            covX += (pt[0] - hull.centroidX) * (water[i] - sumWater) * pt[3];
            covZ += (pt[2] - hull.centroidZ) * (water[i] - sumWater) * pt[3];
        }
        double slopeAcrossX = covX / (hull.varX + 0.08);   // water rises toward +x (right)
        double slopeAlongZ = covZ / (hull.varZ + 0.08);    // water rises toward +z (bow)

        state.inWater = submergedCount > 0;
        double prevVy = state.vy;

        if (state.inWater) {
            // Heave: damped spring about the rest draft; gravity wins once the hull is clearly airborne.
            double w = hull.heaveOmega;
            double heaveAcc = w * w * sumDepthErr * 1.0 - 2.0 * ZETA_HEAVE * w * state.vy;
            heaveAcc = clamp(heaveAcc, -GRAVITY * 1.1, 0.26);
            state.vy += heaveAcc * dt;

            if (!state.capsized) {
                double targetPitch = clamp(-Math.toDegrees(Math.atan(slopeAlongZ)) * 0.9, -34.0, 34.0);
                double targetRoll = Math.toDegrees(Math.atan(slopeAcrossX)) * 0.95;

                if (weather != null) {
                    double crossWind = rightX * weather.windDirX() + rightZ * weather.windDirZ();
                    double sailHeel = crossWind * weather.windStrength * Math.min(12.0, hull.totalSailArea) * 0.55 / hull.stability;
                    targetRoll += clamp(sailHeel, -22.0, 22.0);
                }
                targetRoll = clamp(targetRoll, -52.0, 52.0);

                double pw = hull.pitchOmega;
                double rw = hull.rollOmega;
                double pitchAcc = pw * pw * (targetPitch - state.pitchDeg) - 2.0 * ZETA_PITCH * pw * state.pitchVel;
                double rollAcc = rw * rw * (targetRoll - state.rollDeg) - 2.0 * ZETA_ROLL * rw * state.rollVel;
                state.pitchVel += (float) (pitchAcc * dt);
                state.rollVel += (float) (rollAcc * dt);
                if (Math.abs(state.rollDeg) > hull.capsizeRollDeg) state.capsized = true;
            } else {
                double capsizeTarget = state.rollDeg >= 0 ? 158.0 : -158.0;
                state.rollVel += (float) ((capsizeTarget - state.rollDeg) * 0.03 * dt);
                state.pitchVel += (float) ((0.0 - state.pitchDeg) * 0.03 * dt);
                state.pitchVel *= (float) Math.pow(0.80, dt);
                state.rollVel *= (float) Math.pow(0.84, dt);
            }

            double responsiveness = state.capsized ? 0.15 : 1.0;
            double turnRate = (2.15 + 1.8 / (1.0 + hull.length * 0.18)) * responsiveness;
            state.yawVel += (float) ((input.steer * turnRate - state.yawVel * 0.24) * dt);

            double massDrag = clamp(1.25 / (1.0 + 0.12 * Math.sqrt(hull.totalMass / 2000.0)), 0.5, 1.2);
            double accel = (0.022 + 0.018 * (hull.maxSpeed / 0.45)) * responsiveness * massDrag;
            state.vx += fwdX * input.throttle * accel * dt;
            state.vz += fwdZ * input.throttle * accel * dt;

            if (weather != null && !state.capsized) {
                double sailBoost = Math.min(2.6, 0.25 + hull.totalSailArea * 0.18);
                double windAlign = Math.max(-0.25, fwdX * weather.windDirX() + fwdZ * weather.windDirZ());
                double push = weather.windStrength * sailBoost * (0.0045 + 0.0085 * Math.max(0.0, windAlign));
                state.vx += weather.windDirX() * push * dt;
                state.vz += weather.windDirZ() * push * dt;
            }

            if (weather != null) {
                // Gravity slides the hull down the wave face. The slope in world axes comes from the fit
                // rotated back out of ship space, and is capped so a tsunami front shoves but never launches.
                double slopeWorldX = slopeAcrossX * rightX + slopeAlongZ * fwdX;
                double slopeWorldZ = slopeAcrossX * rightZ + slopeAlongZ * fwdZ;
                state.vx -= clamp(slopeWorldX, -0.55, 0.55) * 0.05 * dt;
                state.vz -= clamp(slopeWorldZ, -0.55, 0.55) * 0.05 * dt;

                // A passing tsunami carries everything on its crest along with it.
                double carry = tsunamiCarryFraction(state.x, state.z, timeTicks, weather);
                if (carry > 0.0) {
                    state.vx += weather.tsunamiDirX * carry * 0.035 * dt;
                    state.vz += weather.tsunamiDirZ * carry * 0.035 * dt;
                }
            }

            double forwardVel = state.vx * fwdX + state.vz * fwdZ;
            double sideVel = state.vx * rightX + state.vz * rightZ;
            forwardVel *= Math.pow(0.935, dt);
            sideVel *= Math.pow(0.76, dt);
            forwardVel = clamp(forwardVel, -hull.maxSpeed * 0.55, hull.maxSpeed * (1.0 + 1.0 * tsunamiCarryFraction(state.x, state.z, timeTicks, weather)));
            state.vx = fwdX * forwardVel + rightX * sideVel;
            state.vz = fwdZ * forwardVel + rightZ * sideVel;
        } else {
            state.vy -= GRAVITY * dt;
            state.vx *= Math.pow(0.97, dt);
            state.vz *= Math.pow(0.97, dt);
            state.pitchVel *= (float) Math.pow(0.88, dt);
            state.rollVel *= (float) Math.pow(0.88, dt);
            state.yawVel *= (float) Math.pow(0.85, dt);
        }

        state.x += state.vx * dt;
        state.y += state.vy * dt;
        state.z += state.vz * dt;
        state.yawDeg = wrapDegrees(state.yawDeg + state.yawVel * (float) dt);
        state.pitchDeg = (float) clamp(state.pitchDeg + state.pitchVel * dt, -55.0, 55.0);
        state.rollDeg = (float) clamp(state.rollDeg + state.rollVel * dt, -175.0, 175.0);

        // Spray: hull dropping into a trough, or pitching hard, throws water up.
        double dive = state.inWater ? Math.max(0.0, prevVy - state.vy) : 0.0;
        state.splash = clamp(dive * 5.0 + Math.abs(state.pitchVel) * 0.04 + Math.abs(state.rollVel) * 0.02, 0.0, 1.0);
    }

    /** 0..1 how deep inside a live tsunami crest this point is. */
    public static double tsunamiCarryFraction(double x, double z, double timeTicks, OceanWeatherEngine.WeatherState weather) {
        if (weather == null || !weather.isTsunamiLive(timeTicks) || weather.tsunamiHeight <= 0.0) return 0.0;
        double lift = OceanWeatherEngine.sampleTsunamiLift(x, z, timeTicks, weather);
        return clamp(lift / weather.tsunamiHeight, 0.0, 1.0);
    }

    public static void applyKrakenRollImpulse(ShipMotionState state, HullStats hull, float sideSign, float strength) {
        // Angular response falls off with mass roughly as mass^-0.45: a slam that flips a raft only heels a galleon.
        double massFactor = clamp(Math.pow(4200.0 / hull.totalMass, 0.45), 0.03, 2.20);
        state.rollVel += (float) (sideSign * strength * massFactor * 0.617);
        state.vy += 0.18 * massFactor;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static float wrapDegrees(float deg) {
        float d = deg % 360.0f;
        if (d >= 180.0f) d -= 360.0f;
        if (d < -180.0f) d += 360.0f;
        return d;
    }
}
