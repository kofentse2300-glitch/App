package dev.relics.arcane;

import dev.relics.arcane.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;

/** Used only by the build server (-Darcane.selftest=true): fire every effect once, then stop. */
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
            StasisEntity.spawn(level, null, c);
            BeamEntity.spawn(level, null, c.add(0, 5, 0));
            MeteorEntity.spawn(level, null, c.add(12, 30, -8), new Vec3(0, -1.4, 0), 4);
            BoulderEntity.ripUp(level, null, sp.offset(-6, -1, -6), 2);
        }
        if (ticks == 320) {
            LogManager.getLogger().info("SELFTEST OK: all effects ran for 300 ticks");
            server.halt(false);
            server = null;
        }
    }
}
