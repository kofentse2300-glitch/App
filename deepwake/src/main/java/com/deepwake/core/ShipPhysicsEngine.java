package com.deepwake.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure Archimedes multi-point buoyancy, wind propulsion, rudder steering, and capsize
 * physics engine. Works identically for a tiny 3-plank raft or a massive 40-block galleon.
 */
public final class ShipPhysicsEngine {
    public static final double GRAVITY = 0.046;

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
        public final List<double[]> buoyancyPoints;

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
        }

        public double draftRatio() {
            return clamp(totalMass / totalBuoyancyCapacity, 0.15, 0.98);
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
        }

        double comX = sumX / mass;
        double comY = sumY / mass;
        double comZ = sumZ / mass;
        List<double[]> pts = new ArrayList<>();
        double rx = Math.max(0.6, (maxX - minX) * 0.45);
        double rz = Math.max(0.6, (maxZ - minZ) * 0.45);
        pts.add(new double[]{-rx, minY, -rz, 0.20});
        pts.add(new double[]{rx, minY, -rz, 0.20});
        pts.add(new double[]{-rx, minY, rz, 0.20});
        pts.add(new double[]{rx, minY, rz, 0.20});
        pts.add(new double[]{0.0, minY, 0.0, 0.20});
        return new HullStats(blocks.size(), mass, buoy, sail, 40.0 + hp * 2.5,
                comX, comY, comZ, minX, maxX, minY, maxY, minZ, maxZ, pts);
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

        double avgWaveY = 0.0;
        double pitchTorque = 0.0;
        double rollTorque = 0.0;
        int submergedCount = 0;

        double draftOffset = hull.draftRatio() * 0.85;
        for (double[] pt : hull.buoyancyPoints) {
            double lx = pt[0];
            double lz = pt[2];
            double weight = pt[3];
            double wx = state.x + rightX * lx + fwdX * lz;
            double wz = state.z + rightZ * lx + fwdZ * lz;
            double waterY = OceanWeatherEngine.sampleWaveHeight(wx, wz, timeTicks, weather);
            avgWaveY += waterY * weight;
            double hullPointY = state.y + pt[1] + draftOffset;
            double submergence = waterY - hullPointY;
            if (submergence > -0.35) submergedCount++;
            pitchTorque += submergence * (lz / Math.max(1.0, hull.length * 0.5)) * weight;
            rollTorque += submergence * (lx / Math.max(1.0, hull.beam * 0.5)) * weight;
        }

        state.inWater = submergedCount > 0;
        double centerDiff = avgWaveY - (state.y + hull.minY + draftOffset * 0.4);

        if (state.inWater) {
            double springK = 0.085 * (1.15 - hull.draftRatio() * 0.35);
            double buoyForce = clamp(centerDiff * springK, -0.25, 0.34);
            state.vy += (buoyForce - GRAVITY * 0.35) * dt;
            state.vy *= Math.pow(0.76, dt);

            double sizeDamping = 1.0 / (1.0 + Math.sqrt(Math.max(1.0, hull.blockCount)) * 0.14);
            if (!state.capsized) {
                double targetPitch = clamp(-pitchTorque * 22.0, -34.0, 34.0);
                double targetRoll = clamp(rollTorque * 24.0, -42.0, 42.0);
                state.pitchVel += (targetPitch - state.pitchDeg) * (0.095 + 0.05 * sizeDamping) * dt;
                state.rollVel += (targetRoll - state.rollDeg) * (0.085 + 0.05 * sizeDamping) * dt;
                if (Math.abs(state.rollDeg) > 68.0) state.capsized = true;
            } else {
                double capsizeTarget = state.rollDeg >= 0 ? 158.0 : -158.0;
                state.rollVel += (capsizeTarget - state.rollDeg) * 0.03 * dt;
                state.pitchVel += (0.0 - state.pitchDeg) * 0.03 * dt;
            }
            state.pitchVel *= Math.pow(0.80, dt);
            state.rollVel *= Math.pow(0.84, dt);

            double responsiveness = state.capsized ? 0.15 : 1.0;
            double turnRate = (2.15 + 1.8 / (1.0 + hull.length * 0.18)) * responsiveness;
            state.yawVel += (input.steer * turnRate - state.yawVel * 0.24) * dt;

            double accel = (0.022 + 0.018 * (hull.maxSpeed / 0.45)) * responsiveness;
            state.vx += fwdX * input.throttle * accel * dt;
            state.vz += fwdZ * input.throttle * accel * dt;

            if (weather != null && !state.capsized) {
                double sailBoost = Math.min(2.6, 0.25 + hull.totalSailArea * 0.18);
                double windAlign = Math.max(-0.25, fwdX * weather.windDirX() + fwdZ * weather.windDirZ());
                double push = weather.windStrength * sailBoost * (0.0045 + 0.0085 * Math.max(0.0, windAlign));
                state.vx += weather.windDirX() * push * dt;
                state.vz += weather.windDirZ() * push * dt;

                double crossWind = rightX * weather.windDirX() + rightZ * weather.windDirZ();
                state.rollVel += crossWind * weather.windStrength * Math.min(1.5, hull.totalSailArea * 0.08) * 0.22 * dt;
            }

            if (weather != null) {
                double[] slope = OceanWeatherEngine.sampleWaveSlope(state.x, state.z, timeTicks, weather);
                state.vx -= slope[0] * 0.065 * dt;
                state.vz -= slope[1] * 0.065 * dt;
            }

            double forwardVel = state.vx * fwdX + state.vz * fwdZ;
            double sideVel = state.vx * rightX + state.vz * rightZ;
            forwardVel *= Math.pow(0.935, dt);
            sideVel *= Math.pow(0.76, dt);
            forwardVel = clamp(forwardVel, -hull.maxSpeed * 0.55, hull.maxSpeed);
            state.vx = fwdX * forwardVel + rightX * sideVel;
            state.vz = fwdZ * forwardVel + rightZ * sideVel;
        } else {
            state.vy -= GRAVITY * dt;
            state.vx *= Math.pow(0.97, dt);
            state.vz *= Math.pow(0.97, dt);
            state.pitchVel *= Math.pow(0.88, dt);
            state.rollVel *= Math.pow(0.88, dt);
            state.yawVel *= Math.pow(0.85, dt);
        }

        state.x += state.vx * dt;
        state.y += state.vy * dt;
        state.z += state.vz * dt;
        state.yawDeg = wrapDegrees(state.yawDeg + state.yawVel * (float) dt);
        state.pitchDeg = (float) clamp(state.pitchDeg + state.pitchVel * dt, -55.0, 55.0);
        state.rollDeg = (float) clamp(state.rollDeg + state.rollVel * dt, -175.0, 175.0);
    }

    public static void applyKrakenRollImpulse(ShipMotionState state, HullStats hull, float sideSign, float strength) {
        double massFactor = clamp(4200.0 / hull.totalMass, 0.38, 2.20);
        state.rollVel += (float) (sideSign * strength * massFactor);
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
