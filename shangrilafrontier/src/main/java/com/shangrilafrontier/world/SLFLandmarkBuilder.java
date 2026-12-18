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

        // Broad sculpted clay courtyard + clear trees/obstacles for panoramic anime vista
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 16.2) {
                    Block ground = d < 6.8 ? SLFBlocks.ANCIENT_STONE_PATH.get() : SLFBlocks.FIRSTIA_CLAY_GRASS.get();
                    BlockPos p = new BlockPos(base.getX() + dx, base.getY(), base.getZ() + dz);
                    level.setBlockAndUpdate(p, ground.defaultBlockState());
                    for (int cy = 1; cy <= 8; cy++) {
                        BlockPos up = p.above(cy);
                        if (!level.getBlockState(up).isAir() && !level.getBlockState(up).is(SLFBlocks.LANDMARK_FIRSTIA.get())) {
                            level.setBlockAndUpdate(up, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        // Firstia Archway & Fountain landmark framed in front of spawn
        level.setBlockAndUpdate(base.above().north(8), SLFBlocks.LANDMARK_FIRSTIA.get().defaultBlockState());

        // Lush framing curved sakura & Vorpal Great trees
        int[][] trees = {{-12, -8}, {12, -8}, {-12, 9}, {12, 9}, {-6, -13}, {6, -13}, {-15, 0}, {15, 0}};
        for (int[] t : trees) {
            BlockPos tp = base.offset(t[0], 1, t[1]);
            Block treeBlock = (t[0] <= 0) ? SLFBlocks.SAKURA_CLAY_TREE.get() : SLFBlocks.VORPAL_GREAT_TREE.get();
            level.setBlockAndUpdate(tp, treeBlock.defaultBlockState());
        }

        // Regional landmarks visible around the horizon
        level.setBlockAndUpdate(base.above().east(24), SLFBlocks.LANDMARK_SECONDIL.get().defaultBlockState());
        level.setBlockAndUpdate(base.above().east(36).north(14), SLFBlocks.LANDMARK_THIRDREMA.get().defaultBlockState());
        level.setBlockAndUpdate(base.above().west(18).south(6), SLFBlocks.LANDMARK_RABITUZA.get().defaultBlockState());
        level.setBlockAndUpdate(base.above().west(24).north(18), SLFBlocks.LANDMARK_GRAVEYARD.get().defaultBlockState());

        // Spawn Emul RIGHT IN FRONT of the player (4.5 blocks north) facing south toward spawn!
        EmulNpcEntity emul = SLFEntities.EMUL_NPC.get().create(level);
        if (emul != null) {
            emul.moveTo(base.getX() + 0.5, base.getY() + 1.05, base.getZ() - 4.2, 0f, 0f);
            level.addFreshEntity(emul);
        }

        // Spawn Vysache right beside the crimson Rabituza Torii gate
        VysacheNpcEntity vysache = SLFEntities.VYSACHE_NPC.get().create(level);
        if (vysache != null) {
            int vx = base.getX() - 16;
            int vz = base.getZ() + 6;
            vysache.moveTo(vx + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, vx, vz) + 0.1, vz + 0.5, 90f, 0f);
            level.addFreshEntity(vysache);
        }

        // Friendly Vorpal Bunnies near Rabituza shrine
        for (int i = 0; i < 3; i++) {
            VorpalBunnyEntity b = SLFEntities.VORPAL_BUNNY.get().create(level);
            if (b != null) {
                int bx = base.getX() - 18 + i * 2;
                int bz = base.getZ() + 9 + (i % 2);
                b.moveTo(bx + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) + 0.1, bz + 0.5, 0f, 0f);
                level.addFreshEntity(b);
            }
        }

        // Rampant Forest starter trail mobs east of Firstia
        for (int i = 0; i < 4; i++) {
            GoblinEntity g = SLFEntities.GOBLIN.get().create(level);
            if (g != null) {
                int gx = base.getX() + 19 + i * 4;
                int gz = base.getZ() - 4 + i * 3;
                g.moveTo(gx + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz) + 0.1, gz + 0.5, 0f, 0f);
                level.addFreshEntity(g);
            }
        }
        MudFrogEntity frog = SLFEntities.MUD_FROG.get().create(level);
        if (frog != null) {
            int fx = base.getX() + 26;
            int fz = base.getZ() + 8;
            frog.moveTo(fx + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz) + 0.1, fz + 0.5, 0f, 0f);
            level.addFreshEntity(frog);
        }
        RavenousSnakeEntity snake = SLFEntities.RAVENOUS_SNAKE.get().create(level);
        if (snake != null) {
            int sx = base.getX() + 34;
            int sz = base.getZ() + 2;
            snake.moveTo(sx + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz) + 0.1, sz + 0.5, 0f, 0f);
            level.addFreshEntity(snake);
        }
    }

    private SLFLandmarkBuilder() {}
}
