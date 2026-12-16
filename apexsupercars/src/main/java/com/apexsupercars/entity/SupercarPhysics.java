package com.apexsupercars.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Pure physics, gear simulation, 1-3 block ramp stepping, and 4+ block wall climbing math.
 */
public final class SupercarPhysics {
    public static final float WHEEL_RADIUS = 0.38f;
    public static final double GRAVITY = 0.075;

    private SupercarPhysics() {}

    public static final class StepResult {
        public double nextSpeed;
        public double lateralSpeed;
        public double motionY;
        public float pitchTarget;
        public float rollTarget;
        public float steerAngle;
        public boolean climbingWall;
        public boolean rampClimbing;
        public int gear;
        public float rpmNorm;
        public double stepUpY;
    }

    public static int computeGear(double absSpeed, double maxSpeed) {
        if (absSpeed < 0.04) return 1;
        double ratio = Mth.clamp(absSpeed / Math.max(0.5, maxSpeed), 0.0, 1.0);
        return Mth.clamp(1 + (int) Math.floor(ratio * 5.99), 1, 6);
    }

    public static float computeRpmNorm(double absSpeed, double maxSpeed, int gear) {
        double ratio = Mth.clamp(absSpeed / Math.max(0.5, maxSpeed), 0.0, 1.0);
        double gearSpan = 1.0 / 6.0;
        double gearMin = (gear - 1) * gearSpan * 0.78;
        double inGear = (ratio - gearMin) / (gearSpan * 1.15);
        return (float) Mth.clamp(0.22 + inGear * 0.76, 0.20, 0.99);
    }

    /**
     * Probes the highest solid terrain surface directly ahead of the car within [0..maxProbeHeight].
     * Returns height delta relative to carY, or -1 if no obstacle ahead.
     */
    public static double probeAheadHeight(Level level, AABB box, double dirX, double dirZ, double probeDist, double maxProbeHeight) {
        double centerX = (box.minX + box.maxX) * 0.5 + dirX * probeDist;
        double centerZ = (box.minZ + box.maxZ) * 0.5 + dirZ * probeDist;
        double baseY = box.minY;

        // Check sample points across car front bumper width
        double perpX = -dirZ * 0.65;
        double perpZ = dirX * 0.65;
        double bestTop = -1.0;

        for (int s = -1; s <= 1; s++) {
            double sx = centerX + perpX * s;
            double sz = centerZ + perpZ * s;
            int bx = Mth.floor(sx);
            int bz = Mth.floor(sz);

            int minBy = Mth.floor(baseY + 0.15);
            int maxBy = Mth.floor(baseY + maxProbeHeight);

            double columnTop = -1.0;
            for (int by = minBy; by <= maxBy; by++) {
                BlockPos bp = new BlockPos(bx, by, bz);
                VoxelShape shape = level.getBlockState(bp).getCollisionShape(level, bp);
                if (!shape.isEmpty()) {
                    double top = by + shape.max(net.minecraft.core.Direction.Axis.Y);
                    if (top > baseY + 0.08) {
                        columnTop = Math.max(columnTop, top - baseY);
                    }
                } else if (columnTop > 0.0) {
                    // Check if there is at least 1.3 blocks of headroom above this surface
                    BlockPos headPos = new BlockPos(bx, by + 1, bz);
                    if (level.getBlockState(headPos).getCollisionShape(level, headPos).isEmpty()) {
                        break;
                    }
                }
            }
            if (columnTop > bestTop) {
                bestTop = columnTop;
            }
        }
        return bestTop;
    }

    /**
     * Checks if there is a solid wall directly ahead at mid-height (used to keep climbing 4+ block walls).
     */
    public static boolean hasSolidWallAhead(Level level, AABB box, double dirX, double dirZ, double dist) {
        double cx = (box.minX + box.maxX) * 0.5 + dirX * dist;
        double cz = (box.minZ + box.maxZ) * 0.5 + dirZ * dist;
        double midY = box.minY + 0.75;
        double highY = box.minY + 1.55;
        BlockPos p1 = BlockPos.containing(cx, midY, cz);
        BlockPos p2 = BlockPos.containing(cx, highY, cz);
        return !level.getBlockState(p1).getCollisionShape(level, p1).isEmpty()
                || !level.getBlockState(p2).getCollisionShape(level, p2).isEmpty();
    }
}
