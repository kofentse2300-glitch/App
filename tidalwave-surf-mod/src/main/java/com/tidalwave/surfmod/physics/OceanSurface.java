package com.tidalwave.surfmod.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

/** World lookups shared by the physics (server) and the swell renderer (client) so they agree. */
public final class OceanSurface {

    public interface ColumnShoal {
        double at(int blockX, int blockZ);
    }

    public static double timeSeconds(Level level, float partialTick) {
        return WaveSimulationEngine.toSeconds(level.getGameTime(), partialTick);
    }

    /** Y of the top of the water surface near yHint, or NaN if there is no water in that column. */
    public static double findWaterTopY(Level level, double x, double yHint, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int startY = Mth.floor(yHint) + 3;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = startY; y >= startY - 12; y--) {
            pos.set(bx, y, bz);
            FluidState fs = level.getFluidState(pos);
            if (fs.is(FluidTags.WATER)) {
                return y + fs.getHeight(level, pos);
            }
        }
        return Double.NaN;
    }

    /** Number of water blocks in a column (0 for beach/land), scanned down from just above refY. */
    public static int waterDepth(Level level, int bx, int bz, int refY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int depth = 0;
        boolean started = false;
        for (int y = refY + 1; y >= refY - 12; y--) {
            pos.set(bx, y, bz);
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                started = true;
                depth++;
            } else if (started) {
                break;
            }
        }
        return depth;
    }

    private static final double[] DEPTH_X = {0, 1, 2, 3, 4, 6, 9};
    private static final double[] SHOAL_Y = {0.30, 0.45, 0.85, 1.25, 1.30, 1.12, 1.00};

    /** Smooth wave-height multiplier from water depth: low on the beach, tall over reefs, 1.0 in deep water. */
    public static double shoalFromDepth(int depth) {
        if (depth <= 0) return SHOAL_Y[0];
        if (depth >= 9) return 1.0;
        for (int i = 1; i < DEPTH_X.length; i++) {
            if (depth <= DEPTH_X[i]) {
                double f = (depth - DEPTH_X[i - 1]) / (DEPTH_X[i] - DEPTH_X[i - 1]);
                return SHOAL_Y[i - 1] + f * (SHOAL_Y[i] - SHOAL_Y[i - 1]);
            }
        }
        return 1.0;
    }

    public static double columnShoal(Level level, int bx, int bz, int refY) {
        return shoalFromDepth(waterDepth(level, bx, bz, refY));
    }

    /** Bilinear blend between block-column centres, so there are no cliffs in wave height. */
    public static double shoalAt(double x, double z, ColumnShoal columns) {
        double u = x - 0.5;
        double v = z - 0.5;
        int bx = Mth.floor(u);
        int bz = Mth.floor(v);
        double fx = u - bx;
        double fz = v - bz;
        double s00 = columns.at(bx, bz);
        double s10 = columns.at(bx + 1, bz);
        double s01 = columns.at(bx, bz + 1);
        double s11 = columns.at(bx + 1, bz + 1);
        return (s00 * (1 - fx) + s10 * fx) * (1 - fz) + (s01 * (1 - fx) + s11 * fx) * fz;
    }

    public static double shoalAt(Level level, double x, double z, int refY) {
        return shoalAt(x, z, (bx, bz) -> columnShoal(level, bx, bz, refY));
    }

    private OceanSurface() {}
}
