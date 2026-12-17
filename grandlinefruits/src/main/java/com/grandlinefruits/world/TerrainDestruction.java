package com.grandlinefruits.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class TerrainDestruction {
    private TerrainDestruction() {}

    public static int carveOrganicCrater(ServerLevel level, Vec3 center, float radius, boolean scorch) {
        if (radius <= 0.4f) return 0;
        int r = Math.min(9, Math.max(1, Math.round(radius)));
        BlockPos origin = BlockPos.containing(center);
        RandomSource rand = level.random;
        int broken = 0;
        int debrisSpawned = 0;
        int maxDebris = Math.min(18, r * 3);

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -Math.max(1, r / 2 + 1); dy <= Math.max(1, r / 2); dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    double norm = Math.sqrt((dx * dx + dz * dz) / (radius * radius) + (dy * dy) / ((radius * 0.65) * (radius * 0.65)));
                    // Organic noise jitter on rim so craters never look boxy
                    double jitter = 0.85 + rand.nextDouble() * 0.30;
                    if (norm > jitter) continue;

                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (pos.getY() <= level.getMinBuildHeight() + 1) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.getFluidState().isSource()) continue;
                    // Never destroy unbreakable blocks (bedrock, barriers, end portal frames) or block entities
                    if (state.getDestroySpeed(level, pos) < 0.0f) continue;
                    if (level.getBlockEntity(pos) != null) continue;

                    if (norm < 0.78) {
                        if (debrisSpawned < maxDebris && rand.nextFloat() < 0.22f && state.isSolidRender(level, pos)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                            FallingBlockEntity debris = FallingBlockEntity.fall(level, pos, state);
                            double vx = (dx == 0 ? (rand.nextDouble() - 0.5) : dx * 0.14) + (rand.nextDouble() - 0.5) * 0.15;
                            double vy = 0.35 + rand.nextDouble() * 0.45;
                            double vz = (dz == 0 ? (rand.nextDouble() - 0.5) : dz * 0.14) + (rand.nextDouble() - 0.5) * 0.15;
                            debris.setDeltaMovement(vx, vy, vz);
                            debris.dropItem = false;
                            debrisSpawned++;
                        } else {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        }
                        broken++;
                    } else if (scorch && rand.nextFloat() < 0.35f && dy <= 0) {
                        if (state.isSolidRender(level, pos)) {
                            level.setBlock(pos, rand.nextFloat() < 0.28f ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
        return broken;
    }
}
