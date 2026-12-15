package com.tidalwave.surfmod.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Turns solid Minecraft terrain blocks into travelling kinetic wave swells
 * beneath the Bizarre Surfboard without permanently destroying player builds.
 */
public final class BizarreBlockWaveEngine {

    /** Terrain swells are much shorter than ocean swells. */
    private static final double TERRAIN_SCALE = 0.45;

    public record BlockWaveSample(
            double baseTopY,
            double waveOffset,
            double surfaceY,
            double normalX,
            double normalY,
            double normalZ,
            double energy
    ) {}

    public static BlockWaveSample sampleTerrainWave(Level level, double x, double yHint, double z, double timeSeconds) {
        double base = findSupportSurfaceY(level, x, yHint, z);
        return sampleWithBase(base, x, z, timeSeconds);
    }

    /** Same as above for a base height you already looked up (NaN base = nothing to ride). */
    public static BlockWaveSample sampleWithBase(double baseTopY, double x, double z, double timeSeconds) {
        WaveSimulationEngine.WaveSample swell = WaveSimulationEngine.sampleWave(x, z, timeSeconds, 1.05);
        double ripple = Math.sin(x * 0.7 - timeSeconds * 5.0) * Math.cos(z * 0.6) * 0.18;
        double waveOffset = (swell.dispY() - swell.lift()) * TERRAIN_SCALE + ripple;
        // the real blocks stay where they are, so the board can never sink below them
        double surfaceY = baseTopY + Math.max(0.0, waveOffset);
        return new BlockWaveSample(baseTopY, waveOffset, surfaceY,
                swell.normalX(), swell.normalY(), swell.normalZ(), swell.foamFactor());
    }

    /** Top of the highest solid block or water surface under yHint, or NaN if there is none close by. */
    public static double findSupportSurfaceY(Level level, double x, double yHint, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int startY = (int) Math.floor(yHint) + 4;
        int minY = Math.max(level.getMinBuildHeight(), (int) Math.floor(yHint) - 24);

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = startY; y >= minY; y--) {
            pos.set(bx, y, bz);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !state.getCollisionShape(level, pos).isEmpty()) {
                return y + 1.0;
            }
            if (!state.getFluidState().isEmpty()) {
                return y + 0.9;
            }
        }
        return Double.NaN;
    }

    private BizarreBlockWaveEngine() {}
}
