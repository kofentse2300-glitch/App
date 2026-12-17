package com.portalgun.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Validates and smartly auto-nudges a 1x2 portal onto a wall, floor, or ceiling
 * so shooting the upper or lower half of a wall always produces a clean, flush
 * doorway aligned with the floor when possible.
 */
public final class PortalPlacement {
    private PortalPlacement() {}

    @Nullable
    public static PortalData tryCreate(Level level, UUID ownerId, PortalColor color,
                                       BlockPos hitPos, Direction face, Vec3 hitLocation,
                                       Direction shooterFacing, @Nullable PortalData existingOpposite) {
        if (face.getAxis().isHorizontal()) {
            // Vertical wall portal: 1 wide x 2 tall (upDir = UP)
            double fracY = hitLocation.y - hitPos.getY();
            // Prefer keeping bottom aligned with floor: try hitPos as bottom first if clicked lower half,
            // otherwise try hitPos as top first.
            BlockPos[] bottomCandidates = fracY < 0.55
                ? new BlockPos[]{ hitPos, hitPos.below() }
                : new BlockPos[]{ hitPos.below(), hitPos };
            for (BlockPos bottom : bottomCandidates) {
                BlockPos top = bottom.above();
                PortalData candidate = buildIfValid(level, ownerId, color, face, Direction.UP,
                    bottom, top, existingOpposite);
                if (candidate != null) return candidate;
            }
            return null;
        } else {
            // Horizontal floor (UP) or ceiling (DOWN) portal: 1 wide x 2 long, aligned with shooter's facing
            Direction primary = shooterFacing.getAxis().isHorizontal() ? shooterFacing : Direction.NORTH;
            Direction[] dirs = new Direction[]{
                primary, primary.getOpposite(), primary.getClockWise(), primary.getCounterClockWise()
            };
            for (Direction upDir : dirs) {
                BlockPos a = hitPos;
                BlockPos b = hitPos.relative(upDir);
                PortalData c1 = buildIfValid(level, ownerId, color, face, upDir, a, b, existingOpposite);
                if (c1 != null) return c1;
                BlockPos aBack = hitPos.relative(upDir.getOpposite());
                PortalData c2 = buildIfValid(level, ownerId, color, face, upDir, aBack, a, existingOpposite);
                if (c2 != null) return c2;
            }
            return null;
        }
    }

    @Nullable
    private static PortalData buildIfValid(Level level, UUID ownerId, PortalColor color,
                                           Direction face, Direction upDir,
                                           BlockPos backA, BlockPos backB,
                                           @Nullable PortalData existingOpposite) {
        if (!isValidBacking(level, backA, face) || !isValidBacking(level, backB, face)) {
            return null;
        }
        BlockPos frontA = backA.relative(face);
        BlockPos frontB = backB.relative(face);
        if (!isOpenFront(level, frontA) || !isOpenFront(level, frontB)) {
            return null;
        }
        // Center lies right on the outward face shared by backA and backB
        double mx = 0.5 * (backA.getX() + backB.getX()) + 0.5 + face.getStepX() * 0.5;
        double my = 0.5 * (backA.getY() + backB.getY()) + 0.5 + face.getStepY() * 0.5;
        double mz = 0.5 * (backA.getZ() + backB.getZ()) + 0.5 + face.getStepZ() * 0.5;
        PortalData data = new PortalData(
            UUID.randomUUID(), ownerId, color, face, upDir,
            new Vec3(mx, my, mz), List.of(backA.immutable(), backB.immutable()),
            level.getGameTime()
        );
        if (existingOpposite != null && data.sharesBackingBlock(existingOpposite)) {
            return null;
        }
        return data;
    }

    public static boolean isValidBacking(Level level, BlockPos pos, Direction face) {
        if (!level.isInWorldBounds(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        return state.isFaceSturdy(level, pos, face);
    }

    public static boolean isOpenFront(Level level, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty();
    }

    public static boolean isStillSupported(Level level, PortalData portal) {
        for (BlockPos pos : portal.getBackingBlocks()) {
            if (!level.isLoaded(pos)) return true; // Keep alive until chunk loads
            if (!isValidBacking(level, pos, portal.getFace())) return false;
            if (!isOpenFront(level, pos.relative(portal.getFace()))) return false;
        }
        return true;
    }
}
