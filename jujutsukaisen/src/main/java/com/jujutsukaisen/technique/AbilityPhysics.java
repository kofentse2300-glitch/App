package com.jujutsukaisen.technique;

/**
 * Pure 3D geometry & force math for Limitless and Shrine abilities (decoupled for JUnit testing).
 */
public final class AbilityPhysics {

    /**
     * Distance from point P to line segment AB.
     */
    public static double distanceToSegment(double px, double py, double pz,
                                           double ax, double ay, double az,
                                           double bx, double by, double bz) {
        double abx = bx - ax, aby = by - ay, abz = bz - az;
        double apx = px - ax, apy = py - ay, apz = pz - az;
        double abLenSqr = abx * abx + aby * aby + abz * abz;
        if (abLenSqr < 1.0E-8) {
            return Math.sqrt(apx * apx + apy * apy + apz * apz);
        }
        double t = (apx * abx + apy * aby + apz * abz) / abLenSqr;
        t = Math.max(0.0, Math.min(1.0, t));
        double cx = ax + abx * t;
        double cy = ay + aby * t;
        double cz = az + abz * t;
        double dx = px - cx, dy = py - cy, dz = pz - cz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * Computes normalized pull force vector toward a gravity singularity (Lapse: Blue).
     * Returns [vx, vy, vz].
     */
    public static double[] computePullVelocity(double tx, double ty, double tz,
                                               double cx, double cy, double cz,
                                               double maxStrength) {
        double dx = cx - tx, dy = cy - ty, dz = cz - tz;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 0.35) {
            return new double[]{0.0, 0.04, 0.0};
        }
        double scale = Math.min(maxStrength, dist * 0.28) / dist;
        return new double[]{dx * scale, dy * scale + 0.05, dz * scale};
    }

    /**
     * Computes radial knockback velocity away from a blast origin (Reversal: Red / Fuga).
     */
    public static double[] computeRepelVelocity(double tx, double ty, double tz,
                                                double ox, double oy, double oz,
                                                double radius, double peakForce, double lift) {
        double dx = tx - ox, dy = ty - oy, dz = tz - oz;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > radius) {
            return new double[]{0.0, 0.0, 0.0};
        }
        double falloff = 1.0 - (dist / Math.max(0.1, radius)) * 0.55;
        if (dist < 1.0E-4) {
            return new double[]{0.0, lift, 0.0};
        }
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < 1.0E-4) {
            return new double[]{0.0, peakForce * falloff, 0.0};
        }
        double s = (peakForce * falloff) / horiz;
        return new double[]{dx * s, lift * falloff, dz * s};
    }

    /**
     * Computes Cleave adaptive execution damage: stronger against armored or heavily wounded foes.
     */
    public static float computeCleaveDamage(float basePerSlash, float targetHealth, float targetMaxHealth) {
        float maxHp = Math.max(1.0F, targetMaxHealth);
        float missingRatio = Math.max(0.0F, Math.min(1.0F, 1.0F - (targetHealth / maxHp)));
        return basePerSlash * (1.0F + missingRatio * 0.65F);
    }

    private AbilityPhysics() {}
}
