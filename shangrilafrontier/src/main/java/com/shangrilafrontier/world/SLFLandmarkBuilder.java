package com.shangrilafrontier.world;

import com.shangrilafrontier.core.SLFBlocks;
import com.shangrilafrontier.core.SLFEntities;
import com.shangrilafrontier.entity.EmulNpcEntity;
import com.shangrilafrontier.entity.GoblinEntity;
import com.shangrilafrontier.entity.MudFrogEntity;
import com.shangrilafrontier.entity.RavenousSnakeEntity;
import com.shangrilafrontier.entity.VorpalBunnyEntity;
import com.shangrilafrontier.entity.VysacheNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

public final class SLFLandmarkBuilder {
    public static void ensureFirstiaPlaza(ServerLevel level, BlockPos origin) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.getX(), origin.getZ());
        BlockPos base = new BlockPos(origin.getX(), y - 1, origin.getZ());
        // Circular smooth clay courtyard
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 14.2) {
                    Block ground = d < 6.0 ? SLFBlocks.ANCIENT_STONE_PATH.get() : SLFBlocks.FIRSTIA_CLAY_GRASS.get();
                    BlockPos p = new BlockPos(base.getX() + dx, base.getY(), base.getZ() + dz);
                    level.setBlockAndUpdate(p, ground.defaultBlockState());
                    for (int cy = 1; cy <= 6; cy++) {
                        BlockPos up = p.above(cy);
                        if (!level.getBlockState(up).isAir() && !level.getBlockState(up).is(SLFBlocks.LANDMARK_FIRSTIA.get())) {
                            level.setBlockAndUpdate(up, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
        // Central Firstia Archway & Fountain landmark
        level.setBlockAndUpdate(base.above().north(6), SLFBlocks.LANDMARK_FIRSTIA.get().defaultBlockState());
        // Surrounding curved 3D trees
        int[][] trees = {{-11, -7}, {11, -7}, {-11, 8}, {11, 8}, {-5, -11}, {6, -11}};
        for (int[] t : trees) {
            BlockPos tp = base.offset(t[0], 1, t[1]);
            Block treeBlock = (t[0] < 0) ? SLFBlocks.SAKURA_CLAY_TREE.get() : SLFBlocks.VORPAL_GREAT_TREE.get();
            level.setBlockAndUpdate(tp, treeBlock.defaultBlockState());
        }
        // Secondary regional landmarks placed in open vista ring
        level.setBlockAndUpdate(base.above().east(22), SLFBlocks.LANDMARK_SECONDIL.get().defaultBlockState());
        level.setBlockAndUpdate(base.above().east(32).north(14), SLFBlocks.LANDMARK_THIRDREMA.get().defaultBlockState());
        level.setBlockAndUpdate(base.above().west(20).south(10), SLFBlocks.LANDMARK_RABITUZA.get().defaultBlockState());
        level.setBlockAndUpdate(base.above().west(24).north(16), SLFBlocks.LANDMARK_GRAVEYARD.get().defaultBlockState());

        // Spawn Emul (guide NPC) and Vysache (Forge Master near Rabituza shrine)
        EmulNpcEntity emul = SLFEntities.EMUL_NPC.get().create(level);
        if (emul != null) {
            emul.moveTo(base.getX() + 2.5, base.getY() + 1.1, base.getZ() + 2.5, 180f, 0f);
            level.addFreshEntity(emul);
        }
        VysacheNpcEntity vysache = SLFEntities.VYSACHE_NPC.get().create(level);
        if (vysache != null) {
            vysache.moveTo(base.getX() - 18.0, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base.getX() - 18, base.getZ() + 10) + 0.1, base.getZ() + 10.0, 90f, 0f);
            level.addFreshEntity(vysache);
        }
        // Vorpal Bunnies near Rabituza shrine
        for (int i = 0; i < 3; i++) {
            VorpalBunnyEntity b = SLFEntities.VORPAL_BUNNY.get().create(level);
            if (b != null) {
                int bx = base.getX() - 19 + i * 2;
                int bz = base.getZ() + 13 + (i % 2);
                b.moveTo(bx, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) + 0.1, bz, 0f, 0f);
                level.addFreshEntity(b);
            }
        }
        // Starter Rampant Forest mobs along east trail
        for (int i = 0; i < 3; i++) {
            GoblinEntity g = SLFEntities.GOBLIN.get().create(level);
            if (g != null) {
                int gx = base.getX() + 19 + i * 4;
                int gz = base.getZ() - 3 + i * 3;
                g.moveTo(gx, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz) + 0.1, gz, 0f, 0f);
                level.addFreshEntity(g);
            }
        }
        MudFrogEntity frog = SLFEntities.MUD_FROG.get().create(level);
        if (frog != null) {
            int fx = base.getX() + 26;
            int fz = base.getZ() + 8;
            frog.moveTo(fx, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz) + 0.1, fz, 0f, 0f);
            level.addFreshEntity(frog);
        }
        RavenousSnakeEntity snake = SLFEntities.RAVENOUS_SNAKE.get().create(level);
        if (snake != null) {
            int sx = base.getX() + 34;
            int sz = base.getZ() + 2;
            snake.moveTo(sx, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz) + 0.1, sz, 0f, 0f);
            level.addFreshEntity(snake);
        }
    }

    private SLFLandmarkBuilder() {}
}
