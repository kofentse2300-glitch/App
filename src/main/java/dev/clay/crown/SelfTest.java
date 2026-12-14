package dev.clay.crown;

import dev.clay.crown.clay.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import org.apache.logging.log4j.LogManager;

import java.util.HashMap;
import java.util.Map;

/** Used only by the build server (-Dclaycrown.selftest=true): use every ability once, then stop. */
public final class SelfTest {
    private static MinecraftServer server;
    private static int ticks;
    private static BlockPos ground;
    private static Pig pig;
    private static double pigY;
    private static final Map<BlockPos, BlockState> before = new HashMap<>();

    public static void start(MinecraftServer s) {
        if (!Boolean.getBoolean("claycrown.selftest")) return;
        server = s;
        ticks = 0;
    }

    public static void tick() {
        if (server == null) return;
        ticks++;
        ServerLevel level = server.overworld();
        level.resetEmptyTime();
        FakePlayer p = FakePlayerFactory.getMinecraft(level);
        if (ticks == 20) {
            BlockPos spawn = level.getSharedSpawnPos();
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spawn.getX(), spawn.getZ());
            ground = new BlockPos(spawn.getX(), y, spawn.getZ());   // first air block
            for (BlockPos b : region()) before.put(b.immutable(), level.getBlockState(b));
            p.moveTo(ground.getX() + .5, ground.getY(), ground.getZ() + .5, 0, 16);
            p.setYHeadRot(0);
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ClayCrown.CROWN.get()));
            Sculpt.start(p, Ability.STRETCH.ordinal(), 1);
            LogManager.getLogger().info("SELFTEST START active={}", Sculpt.active(p));
        }
        if (ticks > 20 && ticks <= 60) p.setXRot(16 - (ticks - 20));
        if (ticks == 70) {
            report(level, "STRETCH-held");
            Sculpt.stop(p);
            report(level, "STRETCH-released");
        }
        if (ticks == 75) {
            Sculpt.undo(p);
            report(level, "UNDO");
            p.setXRot(30);
        }
        brush(p, level, Ability.BUILD, 80, 120);
        brush(p, level, Ability.CARVE, 130, 170);
        brush(p, level, Ability.SMOOTH, 180, 200);
        brush(p, level, Ability.FLATTEN, 210, 230);
        if (ticks == 240) {
            for (int i = 0; i < 10; i++) Sculpt.undo(p);
            report(level, "UNDO-ALL");
            pig = EntityType.PIG.create(level);
            pig.moveTo(ground.getX() + .5, ground.getY(), ground.getZ() + 5.5, 0, 0);
            level.addFreshEntity(pig);
        }
        if (ticks == 260) {
            Vec3 to = pig.getBoundingBox().getCenter().subtract(p.getEyePosition());
            p.setXRot((float) Math.toDegrees(-Math.atan2(to.y, to.horizontalDistance())));
            pigY = pig.getY();
            Sculpt.start(p, Ability.STRETCH.ordinal(), 1);
        }
        if (ticks > 260 && ticks <= 290) p.setXRot(p.getXRot() - 1.2f);
        if (ticks == 300) {
            LogManager.getLogger().info("SELFTEST MOB lifted={}", pig.getY() - pigY);
            Sculpt.stop(p);
        }
        if (ticks == 320) {
            LogManager.getLogger().info("SELFTEST OK: finished");
            server.halt(false);
            server = null;
        }
    }

    private static void brush(FakePlayer p, ServerLevel level, Ability a, int from, int to) {
        if (ticks == from) Sculpt.start(p, a.ordinal(), 1);
        if (ticks == to) {
            Sculpt.stop(p);
            report(level, a.name());
        }
    }

    private static Iterable<BlockPos> region() {
        return BlockPos.betweenClosed(ground.offset(-14, -4, -14), ground.offset(14, 14, 18));
    }

    private static void report(ServerLevel level, String label) {
        int clay = 0, changed = 0, solid = 0, top = -99, bottom = 99;
        for (BlockPos b : region()) {
            BlockState s = level.getBlockState(b);
            if (s == before.get(b)) continue;
            changed++;
            if (s.is(ClayCrown.CLAY.get())) {
                clay++;
                if (!s.getCollisionShape(level, b).isEmpty()) solid++;
            }
            top = Math.max(top, b.getY() - ground.getY());
            bottom = Math.min(bottom, b.getY() - ground.getY());
        }
        LogManager.getLogger().info("SELFTEST {} changed={} clay={} walkable={} highest={} lowest={}", label, changed, clay, solid, top, bottom);
    }
}
