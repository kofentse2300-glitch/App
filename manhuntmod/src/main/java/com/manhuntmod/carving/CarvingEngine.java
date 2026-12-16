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
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Mobile-friendly sub-voxel carving & real falling collapse physics.
 * Caps active falling entities & throttles AoE spall so Zalith/Pojav mobile stays fast.
 */
public final class CarvingEngine {
    private static final int MAX_ACTIVE_FALLING = 14;

    private CarvingEngine() {}

    public static void onBulletImpact(ServerLevel level, Vec3 hitPos, Vec3 motion, boolean explosiveFinish) {
        Vec3 dir = motion.lengthSqr() > 1e-6 ? motion.normalize() : new Vec3(0, -1, 0);
        float penetrationBudget = 1.65F;
        Set<BlockPos> touched = new HashSet<>();

        double step = 0.09;
        Vec3 prevPt = hitPos.subtract(dir.scale(0.04));
        for (double dist = 0.0; dist <= 1.65 && penetrationBudget > 0; dist += step) {
            Vec3 curPt = hitPos.add(dir.scale(dist));
            BlockPos bp = BlockPos.containing(curPt);
            BlockState state = level.getBlockState(bp);

            if (!state.isAir() && state.getFluidState().isEmpty()) {
                if (!isCarvable(level, bp, state)) break;
                float hard = Math.max(0.25F, getOriginalHardness(level, bp, state));
                if (!touched.contains(bp) && hard > 12.0F) break;

                CarvedBlockEntity cbe = ensureCarved(level, bp, state);
                if (cbe != null) {
                    Vec3 localA = new Vec3(prevPt.x - bp.getX(), prevPt.y - bp.getY(), prevPt.z - bp.getZ());
                    Vec3 localB = new Vec3(curPt.x - bp.getX(), curPt.y - bp.getY(), curPt.z - bp.getZ());
                    int cut = cbe.carveLine(localA, localB, 1.25);
                    if (!touched.contains(bp)) {
                        cut += cbe.carveSphere(localB, 1.75);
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

        // Throttle 3x3x3 explosive spall to every 3rd tick for mobile CPU performance
        if (explosiveFinish && (level.getGameTime() % 3L == 0L)) {
            BlockPos center = BlockPos.containing(hitPos.add(dir.scale(0.12)));
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 2) continue;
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
                    hitPos.x, hitPos.y, hitPos.z, 48);
            if (level.getGameTime() % 2L == 0L) {
                level.playSound(null, hitPos.x, hitPos.y, hitPos.z, ModSounds.BULLET_IMPACT_STONE.get(), SoundSource.BLOCKS, 0.6F, 0.9F + level.random.nextFloat() * 0.2F);
            }
        }

        int activeFalling = level.getEntitiesOfClass(CarvedFallingEntity.class,
                new AABB(hitPos.x - 32, hitPos.y - 32, hitPos.z - 32, hitPos.x + 32, hitPos.y + 32, hitPos.z + 32)).size();
        int spawnBudget = Math.max(0, MAX_ACTIVE_FALLING - activeFalling);

        Set<BlockPos> removedOrWeak = new HashSet<>();

        for (BlockPos bp : touched) {
            if (level.getBlockEntity(bp) instanceof CarvedBlockEntity cbe) {
                boolean canFallDown = level.getBlockState(bp.below()).canBeReplaced();
                List<long[]> frags = cbe.extractDisconnectedFragments();
                for (long[] mask : frags) {
                    if (canFallDown && spawnBudget > 0) {
                        CarvedFallingEntity.spawnFragment(level, bp, cbe.getOriginalState(), mask);
                        spawnBudget--;
                    }
                }
                if (cbe.isEmpty() || cbe.getSolidRatio() < 0.56F) {
                    BlockState orig = cbe.getOriginalState();
                    long[] mask = cbe.getVoxelsCopy();
                    level.removeBlock(bp, false);
                    removedOrWeak.add(bp);
                    if (!cbe.isEmpty() && canFallDown && spawnBudget > 0) {
                        CarvedFallingEntity.spawnFragment(level, bp, orig, mask);
                        spawnBudget--;
                    } else if (!cbe.isEmpty()) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, orig),
                                bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5, 5, 0.25, 0.25, 0.25, 0.08);
                    }
                } else if (!frags.isEmpty()) {
                    syncOrRemoveCarved(level, bp, cbe);
                    removedOrWeak.add(bp);
                }
            } else if (level.getBlockState(bp).isAir()) {
                removedOrWeak.add(bp);
            }
        }

        if (spawnBudget > 0) {
            checkStructuralAndRoofCollapse(level, touched, removedOrWeak, spawnBudget);
        }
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

    private static void checkStructuralAndRoofCollapse(ServerLevel level, Set<BlockPos> touched, Set<BlockPos> removedOrWeak, int spawnBudget) {
        Set<BlockPos> fallenAll = new HashSet<>();

        // A) Blocks above any removed hole whose support underneath is now air drop straight down!
        for (BlockPos base : removedOrWeak) {
            for (int dy = 1; dy <= 5 && fallenAll.size() < spawnBudget; dy++) {
                BlockPos above = base.above(dy);
                if (fallenAll.contains(above) || !isCollapsableSolid(level, above)) break;
                if (!level.getBlockState(above.below()).canBeReplaced() && !fallenAll.contains(above.below())) break;
                int sides = countSolidSides(level, above);
                if (sides <= 2 || dy <= 2) {
                    if (fallenAll.add(above)) {
                        collapseSingleBlock(level, above);
                    }
                } else {
                    break;
                }
            }
        }

        // B) Cave roof & overhang collapse
        for (BlockPos center : touched) {
            if (fallenAll.size() >= spawnBudget) break;
            BlockPos roofSeed = findRoofSeed(level, center);
            if (roofSeed != null && !fallenAll.contains(roofSeed) && shouldCaveRoofCollapse(level, roofSeed)) {
                List<BlockPos> roofCluster = gatherRoofCollapseCluster(level, roofSeed, Math.min(10, spawnBudget - fallenAll.size()));
                for (BlockPos fp : roofCluster) {
                    if (fallenAll.add(fp)) {
                        collapseSingleBlock(level, fp);
                    }
                }
            }
        }

        if (!fallenAll.isEmpty()) {
            BlockPos first = fallenAll.iterator().next();
            level.playSound(null, first, ModSounds.ROOF_COLLAPSE.get(), SoundSource.BLOCKS, 1.15F, 0.85F + level.random.nextFloat() * 0.2F);
            ModNetwork.sendNear(level, new FxPacket(FxPacket.ROOF_COLLAPSE, 0, first.getX() + 0.5, first.getY(), first.getZ() + 0.5, fallenAll.size(), 0, 0),
                    first.getX(), first.getY(), first.getZ(), 48);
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

    private static BlockPos findRoofSeed(ServerLevel level, BlockPos center) {
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos p = center.above(dy);
            if (isCollapsableSolid(level, p) && level.getBlockState(p.below()).canBeReplaced()) {
                return p;
            }
        }
        return null;
    }

    private static boolean shouldCaveRoofCollapse(ServerLevel level, BlockPos roof) {
        int fractured = 0;
        int airBelow = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos check = roof.offset(dx, 0, dz);
                if (level.getBlockState(check).getBlock() instanceof CarvedBlock) fractured++;
                if (level.getBlockState(check.below()).canBeReplaced()) airBelow++;
            }
        }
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
            // Only drop blocks that actually have open air below them (or rest directly on a dropped roof block!)
            boolean airBelow = level.getBlockState(cur.below()).canBeReplaced() || result.contains(cur.below());
            if (!airBelow) continue;

            if (Math.abs(cur.getX() - seed.getX()) > 2 || Math.abs(cur.getZ() - seed.getZ()) > 2) continue;
            if (cur.getY() < seed.getY() || cur.getY() > seed.getY() + 2) continue;

            result.add(cur);
            for (Direction d : Direction.values()) {
                if (d == Direction.DOWN) continue;
                BlockPos nb = cur.relative(d);
                if (!visited.contains(nb) && isCollapsableSolid(level, nb)) {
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
