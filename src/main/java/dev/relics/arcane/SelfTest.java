package dev.relics.arcane;

import dev.relics.arcane.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;

/** Used only by the build server (-Darcane.selftest=true): fire every effect and move once, then stop. */
public final class SelfTest {
    private static MinecraftServer server;
    private static int ticks;

    public static void start(MinecraftServer s) {
        if (!Boolean.getBoolean("arcane.selftest")) return;
        server = s;
        ticks = 0;
    }

    public static void tick() {
        if (server == null) return;
        ticks++;
        ServerLevel level = server.overworld();
        level.resetEmptyTime();   // with no players a server stops ticking entities after 300 ticks
        BlockPos sp = level.getSharedSpawnPos();
        Vec3 c = Vec3.atCenterOf(sp);
        if (ticks == 10) {
            for (int z = -3; z <= 3; z++)
                for (int y = 0; y <= 3; y++)
                    level.setBlock(sp.offset(5, y, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
            SlashEntity.spawn(level, null, c.add(0, 1, 0), new Vec3(1, 0, 0), 9, 0, 6);
        }
        if (ticks == 40) {
            int halves = 0;
            for (int z = -3; z <= 3; z++)
                if (level.getBlockState(sp.offset(5, 1, z)).is(ArcaneRelics.SLICED.get())) halves++;
            LogManager.getLogger().info("SELFTEST CUT halves={}/7 pieces={}", halves, Destruction.pieceCount());
        }
        if (ticks == 60) {
            SlashEntity.spawn(level, null, c.add(0, 1, 0), new Vec3(1, -0.1, 0), 9, 0, 30);
            GlobeEntity.spawn(level, null, c.add(8, 6, 8), new Vec3(0.2, 0.2, 0.1), 6);
            SingularityEntity.spawn(level, null, c.add(-8, 3, 0));
            ShockwaveEntity.spawn(level, null, c.add(0, 0, 10), 10);
            StasisEntity.spawn(level, null, c, false);
            BeamEntity.spawn(level, null, c.add(0, 5, 0));
            MeteorEntity.spawn(level, null, c.add(12, 30, -8), new Vec3(0, -1.4, 0), 4);
            BoulderEntity.ripUp(level, null, sp.offset(-6, -1, -6), 2);
        }
        if (ticks == 330) {
            var B = net.minecraft.world.level.block.Blocks.class;
            for (int y = 0; y < 8; y++) level.setBlock(sp.offset(40, y, 0), net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState(), 3);
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++)
                    for (int y = 6; y <= 9; y++)
                        if (x != 0 || z != 0 || y > 7) level.setBlock(sp.offset(40 + x, y, z), net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState(), 2);
            for (int x = -4; x <= 4; x++)
                for (int z = -4; z <= 4; z++)
                    for (int y = 0; y < 8; y++) level.setBlock(sp.offset(40 + x, y, 30 + z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            Vec3 tree = Vec3.atCenterOf(sp.offset(36, 1, 0)), hill = Vec3.atCenterOf(sp.offset(33, 2, 30));
            SlashEntity.spawn(level, null, tree, new Vec3(1, 0, 0), 9, 0, 5);
            SlashEntity.spawn(level, null, hill, new Vec3(1, 0, 0), 13, 38, 8);
        }
        if (ticks == 345)
            LogManager.getLogger().info("SELFTEST SEVER bodies={} trees={}", bodies(level).size(), bodies(level).stream().filter(SeveredEntity::isTree).count());
        if (ticks == 450)
            LogManager.getLogger().info("SELFTEST FELL stumpKept={} hillTopBlocksGone={}", !level.getBlockState(sp.offset(40, 0, 0)).isAir(),
                    level.getBlockState(sp.offset(40, 7, 30)).isAir());
        if (ticks == 520)
            LogManager.getLogger().info("SELFTEST LANDED bodiesLeft={} treeTopGone={}", bodies(level).size(), level.getBlockState(sp.offset(40, 5, 0)).isAir());
        // every move of every relic, one after another, cast by a stand-in player
        int step = ticks - 540;
        if (step >= 0 && step < 32 * 12) {
            var p = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
            int move = step % 4, item = step / 12 / 1;
            item = (step / 12) / 4;
            move = (step / 12) % 4;
            if (step % 12 == 0) {
                p.moveTo(c.x - 30, c.y + 1, c.z - 30 + item * 8, 0, 20);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(ArcaneRelics.relics().get(item)));
                Casting.begin(p, move);
            }
            if (step % 12 == 8) {
                Casting.end(p, move);
                LogManager.getLogger().info("SELFTEST MOVE {} {} ok", p.getMainHandItem().getItem().getDescriptionId(), move);
            }
        }
        if (ticks == 1000) {
            LogManager.getLogger().info("SELFTEST OK: finished");
            server.halt(false);
            server = null;
        }
    }

    private static java.util.List<? extends SeveredEntity> bodies(ServerLevel level) {
        return level.getEntities(ArcaneRelics.SEVERED.get(), e -> true);
    }
}
