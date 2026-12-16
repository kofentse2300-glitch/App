package com.manhuntmod.carving;

import com.manhuntmod.ModBlocks;
import com.manhuntmod.ModSounds;
import com.manhuntmod.block.CarvedBlock;
import com.manhuntmod.block.CarvedBlockEntity;
import com.manhuntmod.entity.CarvedFallingEntity;
import com.manhuntmod.network.FxPacket;
import com.manhuntmod.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Handles sub-voxel thin-line bullet carving, explosive spalling,
 * whole/fractured block detachment, and cave-roof / wall collapse physics.
 */
public final class CarvingEngine {
    private CarvingEngine() {}

    public static void onBulletImpact(ServerLevel level, Vec3 hitPos, Vec3 motion, boolean explosiveFinish) {
        Vec3 dir = motion.lengthSqr() > 1e-6 ? motion.normalize() : new Vec3(0, -1, 0);
        float penetrationBudget = 1.95F;
        Set<BlockPos> touched = new HashSet<>();

        double step = 0.07;
        Vec3 prevPt = hitPos.subtract(dir.scale(0.04));
        for (double dist = 0.0; dist <= 1.95 && penetrationBudget > 0; dist += step) {
            Vec3 curPt = hitPos.add(dir.scale(dist));
            BlockPos bp = BlockPos.containing(curPt);
            BlockState state = level.getBlockState(bp);

            if (!state.isAir() && state.getFluidState().isEmpty()) {
                if (!isCarvable(level, bp, state)) {
                    break;
                }
                float hard = Math.max(0.25F, getOriginalHardness(level, bp, state));
                if (!touched.contains(bp) && hard > 12.0F) {
                    break;
                }

                CarvedBlockEntity cbe = ensureCarved(level, bp, state);
                if (cbe != null) {
                    Vec3 localA = new Vec3(prevPt.x - bp.getX(), prevPt.y - bp.getY(), prevPt.z - bp.getZ());
                    Vec3 localB = new Vec3(curPt.x - bp.getX(), curPt.y - bp.getY(), curPt.z - bp.getZ());
                    int cut = cbe.carveLine(localA, localB, 1.25);
                    if (!touched.contains(bp)) {
                        cut += cbe.carveSphere(localB, 1.8);
                        touched.add(bp.immutable());
                        penetrationBudget -= (0.30F + hard * 0.22F);
                    }
                    if (cut > 0) {
                        syncOrRemoveCarved(level, bp, cbe);
                    }
                }
            }
            prevPt = curPt;
        }

        if (explosiveFinish) {
            BlockPos center = BlockPos.containing(hitPos.add(dir.scale(0.15)));
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        BlockPos bp = center.offset(dx, dy, dz);
                        BlockState st = level.getBlockState(bp);
                        if (!isCarvable(level, bp, st)) continue;
                        if (getOriginalHardness(level, bp, st) > 12.0F) continue;
                        CarvedBlockEntity cbe = ensureCarved(level, bp, st);
                        if (cbe != null) {
                            Vec3 local = new Vec3(hitPos.x - bp.getX(), hitPos.y - bp.getY(), hitPos.z - bp.getZ());
                            if (cbe.carveSphere(local, 2.85) > 0) {
                                touched.add(bp.immutable());
                                syncOrRemoveCarved(level, bp, cbe);
                            }
                        }
                    }
                }
            }
        }

        if (!touched.isEmpty()) {
            ModNetwork.sendNear(level, new FxPacket(FxPacket.BLOCK_CARVE, 0, hitPos.x, hitPos.y, hitPos.z, dir.x, dir.y, dir.z),
                    hitPos.x, hitPos.y, hitPos.z, 64);
            level.playSound(null, hitPos.x, hitPos.y, hitPos.z, ModSounds.BULLET_IMPACT_STONE.get(), SoundSource.BLOCKS, 0.7F, 0.9F + level.random.nextFloat() * 0.25F);
        }

        Set<BlockPos> weakenedOrRemoved = new HashSet<>();

        // 1. Intra-block split & whole carved-block collapse if structural integrity drops below 58%
        for (BlockPos bp : touched) {
            if (level.getBlockEntity(bp) instanceof CarvedBlockEntity cbe) {
                List<long[]> frags = cbe.extractDisconnectedFragments();
                for (long[] mask : frags) {
                    CarvedFallingEntity.spawnFragment(level, bp, cbe.getOriginalState(), mask);
                }
                if (cbe.isEmpty() || cbe.getSolidRatio() < 0.58F) {
                    // Whole remaining carved block loses structural grip and falls as a physics block!
                    BlockState orig = cbe.getOriginalState();
                    long[] mask = cbe.getVoxelsCopy();
                    level.removeBlock(bp, false);
                    if (!cbe.isEmpty()) {
                        CarvedFallingEntity.spawnFragment(level, bp, orig, mask);
                    }
                    weakenedOrRemoved.add(bp);
                } else if (!frags.isEmpty()) {
                    syncOrRemoveCarved(level, bp, cbe);
                    weakenedOrRemoved.add(bp);
                }
            } else if (level.getBlockState(bp).isAir()) {
                weakenedOrRemoved.add(bp);
            }
        }

        // 2. Cascade collapse: unsupported blocks above, overhangs, and cave roofs!
        checkStructuralAndRoofCollapse(level, touched, weakenedOrRemoved);
    }

    private static boolean isCarvable(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.getDestroySpeed(level, pos) < 0) return false;
        if (state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN) || state.is(Blocks.BEDROCK)) return false;
        if (state.getBlock() instanceof CarvedBlock) return true;
        return !state.hasBlockEntity();
    }

    private static float getOriginalHardness(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof CarvedBlock && level.getBlockEntity(pos) instanceof CarvedBlockEntity cbe) {
            return cbe.getOriginalState().getDestroySpeed(level, pos);
        }
        return state.getDestroySpeed(level, pos);
    }

    private static CarvedBlockEntity ensureCarved(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof CarvedBlock) {
            return level.getBlockEntity(pos) instanceof CarvedBlockEntity cbe ? cbe : null;
        }
        BlockState orig = state;
        level.setBlock(pos, ModBlocks.CARVED_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof CarvedBlockEntity cbe) {
            cbe.initFromState(orig);
            return cbe;
        }
        return null;
    }

    private static void syncOrRemoveCarved(ServerLevel level, BlockPos pos, CarvedBlockEntity cbe) {
        if (cbe.isEmpty() || cbe.getSolidRatio() < 0.08F) {
            level.removeBlock(pos, false);
        } else {
            cbe.setChanged();
            BlockState s = level.getBlockState(pos);
            level.sendBlockUpdated(pos, s, s, Block.UPDATE_ALL);
        }
    }

    private static void checkStructuralAndRoofCollapse(ServerLevel level, Set<BlockPos> touched, Set<BlockPos> weakenedOrRemoved) {
        Set<BlockPos> fallenAll = new HashSet<>();

        // A) Any undermined blocks directly above damaged/removed spots lose footing and fall as whole blocks!
        for (BlockPos base : weakenedOrRemoved) {
            for (int dy = 1; dy <= 5; dy++) {
                BlockPos above = base.above(dy);
                if (fallenAll.contains(above) || !isCollapsableSolid(level, above)) continue;
                int sideSupport = countSolidSides(level, above);
                boolean unsupportedBelow = !isCollapsableSolid(level, above.below());
                if (unsupportedBelow && (sideSupport <= 2 || dy <= 2)) {
                    if (fallenAll.add(above)) {
                        collapseSingleBlock(level, above);
                    }
                } else {
                    break;
                }
            }
        }

        // B) Detached local clusters around any touched block
        for (BlockPos center : touched) {
            for (Direction d : Direction.values()) {
                if (d == Direction.DOWN) continue;
                BlockPos start = center.relative(d);
                if (fallenAll.contains(start) || !isCollapsableSolid(level, start)) continue;
                List<BlockPos> detached = findDetachedCluster(level, start, 64);
                if (detached != null && !detached.isEmpty()) {
                    for (BlockPos fp : detached) {
                        if (fallenAll.add(fp)) {
                            collapseSingleBlock(level, fp);
                        }
                    }
                }
            }

            // C) Cave Roof / Overhang Fracture: shooting any ceiling or overhang drops a jagged cluster!
            BlockPos roofSeed = findRoofSeed(level, center);
            if (roofSeed != null && !fallenAll.contains(roofSeed)) {
                if (shouldCaveRoofCollapse(level, roofSeed)) {
                    List<BlockPos> roofCluster = gatherRoofCollapseCluster(level, roofSeed, 18);
                    for (BlockPos fp : roofCluster) {
                        if (fallenAll.add(fp)) {
                            collapseSingleBlock(level, fp);
                        }
                    }
                }
            }
        }

        if (!fallenAll.isEmpty()) {
            BlockPos first = fallenAll.iterator().next();
            level.playSound(null, first, ModSounds.ROOF_COLLAPSE.get(), SoundSource.BLOCKS, 1.3F, 0.85F + level.random.nextFloat() * 0.25F);
            ModNetwork.sendNear(level, new FxPacket(FxPacket.ROOF_COLLAPSE, 0, first.getX() + 0.5, first.getY(), first.getZ() + 0.5, fallenAll.size(), 0, 0),
                    first.getX(), first.getY(), first.getZ(), 64);
        }
    }

    private static int countSolidSides(ServerLevel level, BlockPos pos) {
        int c = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (isCollapsableSolid(level, pos.relative(d))) c++;
        }
        return c;
    }

    private static boolean isCollapsableSolid(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        if (s.getDestroySpeed(level, pos) < 0) return false;
        if (s.is(Blocks.BEDROCK) || s.is(Blocks.OBSIDIAN)) return false;
        if (s.getBlock() instanceof CarvedBlock) {
            return level.getBlockEntity(pos) instanceof CarvedBlockEntity cbe && !cbe.isEmpty();
        }
        return !s.hasBlockEntity() && s.isSolid();
    }

    private static List<BlockPos> findDetachedCluster(ServerLevel level, BlockPos start, int maxBlocks) {
        List<BlockPos> cluster = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        visited.add(start);
        q.add(start);

        while (!q.isEmpty()) {
            BlockPos cur = q.poll();
            cluster.add(cur);
            if (cluster.size() > maxBlocks) return null;
            if (cur.getY() <= level.getMinBuildHeight() + 2) return null;

            for (Direction d : Direction.values()) {
                BlockPos nb = cur.relative(d);
                if (visited.contains(nb)) continue;
                if (!isCollapsableSolid(level, nb)) continue;
                if (level.getBlockEntity(nb) instanceof CarvedBlockEntity cbe && cbe.getSolidRatio() < 0.62F) {
                    continue;
                }
                visited.add(nb);
                q.add(nb);
            }
        }
        return cluster;
    }

    private static BlockPos findRoofSeed(ServerLevel level, BlockPos center) {
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos p = center.above(dy);
            if (isCollapsableSolid(level, p) && (level.getBlockState(p.below()).isAir() || level.getBlockState(p.below(2)).isAir())) {
                return p;
            }
        }
        return null;
    }

    private static boolean shouldCaveRoofCollapse(ServerLevel level, BlockPos roof) {
        int fractured = 0;
        int airBelow = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos check = roof.offset(dx, 0, dz);
                BlockState st = level.getBlockState(check);
                if (st.getBlock() instanceof CarvedBlock) fractured++;
                if (level.getBlockState(check.below()).isAir()) airBelow++;
            }
        }
        // Any shot overhang/ceiling with >= 3 air blocks below and any carved fracture collapses!
        return airBelow >= 3 && fractured >= 1;
    }

    private static List<BlockPos> gatherRoofCollapseCluster(ServerLevel level, BlockPos seed, int maxBlocks) {
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        visited.add(seed);
        q.add(seed);

        while (!q.isEmpty() && result.size() < maxBlocks) {
            BlockPos cur = q.poll();
            if (!isCollapsableSolid(level, cur)) continue;
            if (Math.abs(cur.getX() - seed.getX()) > 2 || Math.abs(cur.getZ() - seed.getZ()) > 2) continue;
            if (cur.getY() < seed.getY() - 1 || cur.getY() > seed.getY() + 2) continue;

            result.add(cur);
            for (Direction d : Direction.values()) {
                BlockPos nb = cur.relative(d);
                if (!visited.contains(nb) && isCollapsableSolid(level, nb)) {
                    if (d == Direction.DOWN && isCollapsableSolid(level, nb.below(2))) continue;
                    visited.add(nb);
                    q.add(nb);
                }
            }
        }
        return result;
    }

    private static void collapseSingleBlock(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CarvedBlock && level.getBlockEntity(pos) instanceof CarvedBlockEntity cbe) {
            BlockState orig = cbe.getOriginalState();
            long[] mask = cbe.getVoxelsCopy();
            level.removeBlock(pos, false);
            CarvedFallingEntity.spawnFragment(level, pos, orig, mask);
        } else if (isCollapsableSolid(level, pos)) {
            level.removeBlock(pos, false);
            CarvedFallingEntity.spawnFull(level, pos, state);
        }
    }
}
