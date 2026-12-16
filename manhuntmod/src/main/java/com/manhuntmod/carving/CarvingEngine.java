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
 * disconnected piece detachment, and structural/cave-roof collapse physics.
 */
public final class CarvingEngine {
    private CarvingEngine() {}

    public static void onBulletImpact(ServerLevel level, Vec3 hitPos, Vec3 motion, boolean explosiveFinish) {
        Vec3 dir = motion.lengthSqr() > 1e-6 ? motion.normalize() : new Vec3(0, -1, 0);
        float penetrationBudget = 1.65F;
        Set<BlockPos> touched = new HashSet<>();

        // Step through entry point and penetrate up to ~1.65 blocks along exact ray trajectory
        double step = 0.08;
        Vec3 prevPt = hitPos.subtract(dir.scale(0.04));
        for (double dist = 0.0; dist <= 1.75 && penetrationBudget > 0; dist += step) {
            Vec3 curPt = hitPos.add(dir.scale(dist));
            BlockPos bp = BlockPos.containing(curPt);
            BlockState state = level.getBlockState(bp);

            if (!state.isAir() && state.getFluidState().isEmpty()) {
                if (!isCarvable(level, bp, state)) {
                    break;
                }
                float hard = Math.max(0.25F, getOriginalHardness(level, bp, state));
                if (!touched.contains(bp) && hard > 12.0F) {
                    // Obsidian / reinforced blocks resist penetration
                    break;
                }

                CarvedBlockEntity cbe = ensureCarved(level, bp, state);
                if (cbe != null) {
                    Vec3 localA = new Vec3(prevPt.x - bp.getX(), prevPt.y - bp.getY(), prevPt.z - bp.getZ());
                    Vec3 localB = new Vec3(curPt.x - bp.getX(), curPt.y - bp.getY(), curPt.z - bp.getZ());
                    // Razor-thin line carving (radius 1.15 micro-voxels = ~2px thin slit!)
                    int cut = cbe.carveLine(localA, localB, 1.15);
                    if (!touched.contains(bp)) {
                        // Small entry chip
                        cut += cbe.carveSphere(localB, 1.55);
                        touched.add(bp.immutable());
                        penetrationBudget -= (0.35F + hard * 0.25F);
                    }
                    if (cut > 0) {
                        syncOrRemoveCarved(level, bp, cbe);
                    }
                }
            }
            prevPt = curPt;
        }

        // Explosive spall around final impact point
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
                            if (cbe.carveSphere(local, 2.55) > 0) {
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

        // Check intra-block splits & structural/cave-roof collapses
        for (BlockPos bp : touched) {
            if (level.getBlockEntity(bp) instanceof CarvedBlockEntity cbe) {
                List<long[]> frags = cbe.extractDisconnectedFragments();
                for (long[] mask : frags) {
                    CarvedFallingEntity.spawnFragment(level, bp, cbe.getOriginalState(), mask);
                }
                if (!frags.isEmpty()) {
                    syncOrRemoveCarved(level, bp, cbe);
                }
            }
        }

        checkStructuralAndRoofCollapse(level, touched);
    }

    private static boolean isCarvable(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.getDestroySpeed(level, pos) < 0) return false; // bedrock, barriers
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

    /**
     * Checks two real physics collapse cases:
     * 1. Floating/detached cluster (e.g., severed pillar, arch, cut wall top) -> whole cluster falls!
     * 2. Cave roof / unsupported overhang fracture -> shooting lines into a cave ceiling weakens and drops the roof!
     */
    private static void checkStructuralAndRoofCollapse(ServerLevel level, Set<BlockPos> touched) {
        Set<BlockPos> fallenAll = new HashSet<>();

        for (BlockPos center : touched) {
            // 1) Check immediate neighbors above/around for fully unanchored clusters
            for (Direction d : Direction.values()) {
                if (d == Direction.DOWN) continue;
                BlockPos start = center.relative(d);
                if (fallenAll.contains(start) || !isCollapsableSolid(level, start)) continue;
                List<BlockPos> detached = findDetachedCluster(level, start, 72);
                if (detached != null && !detached.isEmpty()) {
                    for (BlockPos fp : detached) {
                        if (fallenAll.add(fp)) {
                            collapseSingleBlock(level, fp);
                        }
                    }
                }
            }

            // 2) Cave Roof Collapse: if this shot hit a ceiling block (air directly below within 1..2 blocks)
            // or a fractured block above air, trigger a jagged cave-roof cave-in when local support is weak!
            BlockPos roofSeed = findRoofSeed(level, center);
            if (roofSeed != null && !fallenAll.contains(roofSeed)) {
                if (shouldCaveRoofCollapse(level, roofSeed)) {
                    List<BlockPos> roofCluster = gatherRoofCollapseCluster(level, roofSeed, 24);
                    if (!roofCluster.isEmpty()) {
                        for (BlockPos fp : roofCluster) {
                            if (fallenAll.add(fp)) {
                                collapseSingleBlock(level, fp);
                            }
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
            if (cluster.size() > maxBlocks) {
                // Reached large connected world terrain -> anchored
                return null;
            }
            // Check if resting directly on a block that isn't part of this cluster and has a floor column
            BlockPos below = cur.below();
            if (below.getY() <= level.getMinBuildHeight() + 1) return null;

            for (Direction d : Direction.values()) {
                BlockPos nb = cur.relative(d);
                if (visited.contains(nb)) continue;
                if (!isCollapsableSolid(level, nb)) continue;
                // Heavily carved blocks (< 42% intact) act as weak/severed joints
                if (level.getBlockEntity(nb) instanceof CarvedBlockEntity cbe && cbe.getSolidRatio() < 0.42F) {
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
            if (isCollapsableSolid(level, p) && level.getBlockState(p.below()).isAir()) {
                return p;
            }
        }
        return null;
    }

    private static boolean shouldCaveRoofCollapse(ServerLevel level, BlockPos roof) {
        // Count nearby fractured/carved blocks & check if a solid vertical pillar exists nearby
        int fractured = 0;
        int airBelowCount = 0;
        boolean hasNearPillar = false;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos check = roof.offset(dx, 0, dz);
                BlockState st = level.getBlockState(check);
                if (st.getBlock() instanceof CarvedBlock) {
                    fractured++;
                }
                if (level.getBlockState(check.below()).isAir()) {
                    airBelowCount++;
                } else if (Math.abs(dx) + Math.abs(dz) <= 2) {
                    // Check if there is a vertical pillar going down >= 3 blocks
                    if (isCollapsableSolid(level, check.below()) && isCollapsableSolid(level, check.below(2)) && isCollapsableSolid(level, check.below(3))) {
                        hasNearPillar = true;
                    }
                }
            }
        }
        // Collapse when roof hangs over open cave air without nearby pillar, or multiple roof blocks are fractured!
        return airBelowCount >= 4 && (!hasNearPillar || fractured >= 2);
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
            // Keep cave roof collapse local around the shot fault line (radius <= 3 horizontal, +2 vertical)
            if (Math.abs(cur.getX() - seed.getX()) > 3 || Math.abs(cur.getZ() - seed.getZ()) > 3) continue;
            if (cur.getY() < seed.getY() - 1 || cur.getY() > seed.getY() + 2) continue;

            result.add(cur);
            for (Direction d : Direction.values()) {
                BlockPos nb = cur.relative(d);
                if (!visited.contains(nb) && isCollapsableSolid(level, nb)) {
                    // Don't pull down blocks that form a thick ground pillar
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
