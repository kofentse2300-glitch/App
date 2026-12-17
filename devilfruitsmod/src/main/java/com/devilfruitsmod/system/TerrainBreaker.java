package com.devilfruitsmod.system;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Clean, bounded, chest/bedrock-safe terrain crater & tumbling debris system.
 */
public final class TerrainBreaker {
    public static volatile boolean terrainDamageEnabled = true;

    public static int carveCrater(ServerLevel level, Vec3 center, float radius, boolean scorch, int maxDebris) {
        if (!terrainDamageEnabled || level == null || center == null || radius <= 0.1f) {
            return 0;
        }
        float r = Math.min(11.0f, radius);
        int ri = (int) Math.ceil(r);
        int cx = (int) Math.floor(center.x);
        int cy = (int) Math.floor(center.y);
        int cz = (int) Math.floor(center.z);
        RandomSource rng = level.random;
        int broken = 0;
        int debrisSpawned = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int dx = -ri; dx <= ri; dx++) {
            for (int dz = -ri; dz <= ri; dz++) {
                double horiz2 = dx * dx + dz * dz;
                if (horiz2 > r * r) continue;
                for (int dy = -ri; dy <= Math.max(2, (int) Math.ceil(r * 0.72)); dy++) {
                    double distNorm = Math.sqrt((horiz2 + (dy * dy * 1.45)) / (r * r));
                    double jitter = 0.88 + rng.nextDouble() * 0.20;
                    if (distNorm > jitter) continue;
                    pos.set(cx + dx, cy + dy, cz + dz);
                    if (pos.getY() <= level.getMinBuildHeight()) continue;
                    BlockState state = level.getBlockState(pos);
                    if (!canBreak(level, pos, state)) continue;

                    // Rim edge: occasionally toss solid block as dramatic tumbling rubble
                    boolean isRim = distNorm > 0.62 && dy >= -1;
                    if (isRim && debrisSpawned < maxDebris && rng.nextFloat() < 0.18f && state.isSolidRender(level, pos)) {
                        FallingBlockEntity fb = FallingBlockEntity.fall(level, pos.immutable(), state);
                        fb.dropItem = false;
                        fb.disableDrop();
                        double outX = dx == 0 ? (rng.nextDouble() - 0.5) : dx;
                        double outZ = dz == 0 ? (rng.nextDouble() - 0.5) : dz;
                        Vec3 out = new Vec3(outX, 0.0, outZ).normalize();
                        double spd = 0.28 + rng.nextDouble() * (0.28 + r * 0.045);
                        fb.setDeltaMovement(out.x * spd, 0.48 + rng.nextDouble() * 0.45, out.z * spd);
                        fb.time = 2;
                        debrisSpawned++;
                    } else {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                    broken++;
                }

                // Optional subtle scorched basalt/fire rim on Red Hawk / Red Roc / Lightning Grab
                if (scorch && rng.nextFloat() < 0.22f) {
                    for (int dy = -ri; dy <= 1; dy++) {
                        pos.set(cx + dx, cy + dy, cz + dz);
                        BlockState below = level.getBlockState(pos);
                        BlockPos abovePos = pos.above();
                        if (below.isSolidRender(level, pos) && level.getBlockState(abovePos).isAir()
                                && below.getDestroySpeed(level, pos) >= 0f && level.getBlockEntity(pos) == null) {
                            if (below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.DIRT)) {
                                level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), 3);
                            } else if (rng.nextFloat() < 0.35f && below.is(Blocks.STONE)) {
                                level.setBlock(pos, Blocks.BASALT.defaultBlockState(), 3);
                            }
                            if (rng.nextFloat() < 0.26f) {
                                level.setBlock(abovePos, Blocks.FIRE.defaultBlockState(), 3);
                            }
                            break;
                        }
                    }
                }
            }
        }
        return broken;
    }

    public static boolean canBreak(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0f || hardness > 45.0f) return false; // Protect bedrock, barriers, obsidian, reinforced deepslate
        if (level.getBlockEntity(pos) != null) return false;   // Protect chests, spawners, furnaces
        return !state.is(Blocks.END_PORTAL) && !state.is(Blocks.END_PORTAL_FRAME) && !state.is(Blocks.NETHER_PORTAL);
    }

    private TerrainBreaker() {}
}
