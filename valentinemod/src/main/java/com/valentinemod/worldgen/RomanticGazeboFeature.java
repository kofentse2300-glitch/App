package com.valentinemod.worldgen;

import com.mojang.serialization.Codec;
import com.valentinemod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Generates a delicate 5x5 romantic rose-pillar gazebo with a hanging Heart Lantern,
 * blush quartz center fountain, and petal carpet around the rim.
 */
public class RomanticGazeboFeature extends Feature<NoneFeatureConfiguration> {
    public RomanticGazeboFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos origin = ctx.origin();
        if (origin.getY() < 55 || origin.getY() > 140) return false;
        BlockState ground = level.getBlockState(origin.below());
        if (!ground.isSolid()) return false;

        BlockState pillar = ModBlocks.ROSE_PILLAR.get().defaultBlockState();
        BlockState quartz = ModBlocks.ROSE_QUARTZ_BLOCK.get().defaultBlockState();
        BlockState leaves = ModBlocks.ROSEWOOD_LEAVES.get().defaultBlockState();
        BlockState petal = ModBlocks.ROSE_PETAL_CARPET.get().defaultBlockState();
        BlockState lantern = ModBlocks.HEART_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, true);

        // Floor platform
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                if (corner) continue;
                BlockPos floorPos = origin.offset(dx, -1, dz);
                level.setBlock(floorPos, (Math.abs(dx) + Math.abs(dz) <= 1) ? quartz : Blocks.CALCITE.defaultBlockState(), 2);
                level.setBlock(origin.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(origin.offset(dx, 1, dz), Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(origin.offset(dx, 2, dz), Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(origin.offset(dx, 3, dz), Blocks.AIR.defaultBlockState(), 2);
            }
        }

        // Center miniature rosewater pool
        level.setBlock(origin.below(), Blocks.WATER.defaultBlockState(), 2);

        // 4 Fluted corner pillars
        int[][] corners = {{-2, -1}, {-2, 1}, {2, -1}, {2, 1}, {-1, -2}, {1, -2}, {-1, 2}, {1, 2}};
        for (int[] c : corners) {
            for (int y = 0; y <= 3; y++) {
                if ((Math.abs(c[0]) == 2 && Math.abs(c[1]) == 1) || (Math.abs(c[0]) == 1 && Math.abs(c[1]) == 2)) {
                    level.setBlock(origin.offset(c[0], y, c[1]), y == 3 ? quartz : pillar, 2);
                }
            }
        }

        // Canopy arch with blossom leaves & rose quartz dome
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int dist = Math.abs(dx) + Math.abs(dz);
                if (dist <= 3) {
                    level.setBlock(origin.offset(dx, 4, dz), dist <= 1 ? quartz : leaves, 2);
                }
            }
        }
        level.setBlock(origin.offset(0, 5, 0), ModBlocks.ROSE_QUARTZ_CLUSTER.get().defaultBlockState(), 2);
        level.setBlock(origin.offset(0, 3, 0), lantern, 2);

        // Scattered rose petal border
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
                    BlockPos p = origin.offset(dx, 0, dz);
                    if (level.isEmptyBlock(p) && level.getBlockState(p.below()).isSolid() && ctx.random().nextBoolean()) {
                        level.setBlock(p, petal, 2);
                    }
                }
            }
        }
        return true;
    }
}
