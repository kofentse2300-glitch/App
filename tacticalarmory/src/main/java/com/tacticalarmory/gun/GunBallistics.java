package com.tacticalarmory.gun;

import java.util.Random;

public final class GunBallistics {
    private GunBallistics() {}

    public static float computeSpread(GunSpec spec, boolean aiming, boolean crouching, boolean moving) {
        float base = aiming ? spec.adsSpread : spec.hipSpread;
        if (crouching) base *= 0.72F;
        if (moving) base *= aiming ? 1.25F : 1.40F;
        return Math.max(0.0005F, base);
    }

    public static double[] applySpread(double dx, double dy, double dz, float spread, Random rng) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return new double[]{0, 0, 1};
        double nx = dx / len;
        double ny = dy / len;
        double nz = dz / len;
        double sx = nx + (rng.nextGaussian() * spread * 0.5);
        double sy = ny + (rng.nextGaussian() * spread * 0.5);
        double sz = nz + (rng.nextGaussian() * spread * 0.5);
        double slen = Math.sqrt(sx * sx + sy * sy + sz * sz);
        return new double[]{sx / slen, sy / slen, sz / slen};
    }

    public static float computeDamageAtDistance(GunSpec spec, double distance) {
        if (distance <= 0.0) return spec.damagePerPellet;
        if (distance >= spec.maxRange) return spec.damagePerPellet * 0.35F;
        double t = distance / spec.maxRange;
        double falloff = 1.0 - (0.65 * t * t);
        return (float) (spec.damagePerPellet * Math.max(0.35, falloff));
    }

    public static float computeGravityDropAtDistance(GunSpec spec, double distance) {
        double gravityFactor = spec == GunSpec.M24 ? 0.00035 : (spec == GunSpec.REMINGTON870 ? 0.0020 : 0.00085);
        return (float) (gravityFactor * distance * distance * 0.02);
    }
}
