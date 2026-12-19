package com.inkwellforge.core;

/**
 * Computes classic 8-direction Cuphead shooting vectors along the 2D X/Y stage plane.
 */
public final class AimEvaluator {
    public static double[] computeDirXY(boolean facingRight, int verticalAim) {
        // verticalAim: -1 = down, 0 = straight, +1 = up
        double x = facingRight ? 1.0 : -1.0;
        double y = 0.0;
        if (verticalAim > 0) {
            y = 1.0;
        } else if (verticalAim < 0) {
            y = -0.65;
        }
        double len = Math.sqrt(x * x + y * y);
        return new double[]{x / len, y / len};
    }

    public static double[] computeStraightUp() {
        return new double[]{0.0, 1.0};
    }

    private AimEvaluator() {}
}
