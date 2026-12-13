package dev.relics.arcane;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** All terrain damage goes through here so a huge ability is spread over several ticks. */
public final class Destruction {
    private static final int BLOCKS_PER_TICK = 500;

    private record Job(ServerLevel level, BlockPos pos, Vec3 fling) {}

    private static final ArrayDeque<Job> QUEUE = new ArrayDeque<>();
    private static final List<FallingBlockEntity> DEBRIS = new ArrayList<>();
    private static final Map<BlockPos, Integer> BRIDGE = new HashMap<>();
    private static ServerLevel bridgeLevel;

    public static boolean canBreak(ServerLevel level, BlockPos pos) {
        if (!ArcaneRelics.GRIEFING.get() || !level.isLoaded(pos)) return false;
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || s.hasBlockEntity()) return false;              // chests and machines are safe
        float hard = s.getDestroySpeed(level, pos);
        return hard >= 0 && s.getBlock().getExplosionResistance() < 600; // bedrock, obsidian etc. survive
    }

    /** Queue a block for removal. A non-null fling turns it into flying debris if there is room. */
    public static void shatter(ServerLevel level, BlockPos pos, Vec3 fling) {
        if (QUEUE.size() < 30000) QUEUE.add(new Job(level, pos.immutable(), fling));
    }

    public static void sphere(ServerLevel level, Vec3 c, double r, double flingPower) {
        int n = (int) Math.ceil(r);
        BlockPos o = BlockPos.containing(c);
        for (int y = n; y >= -n; y--)
            for (int x = -n; x <= n; x++)
                for (int z = -n; z <= n; z++) {
                    BlockPos p = o.offset(x, y, z);
                    Vec3 d = Vec3.atCenterOf(p).subtract(c);
                    if (d.lengthSqr() > r * r || level.getBlockState(p).isAir()) continue;
                    boolean shell = d.lengthSqr() > (r - 1.2) * (r - 1.2);
                    Vec3 v = shell && level.random.nextInt(3) == 0
                            ? d.normalize().scale(flingPower).add(0, flingPower * 0.7, 0) : null;
                    shatter(level, p, v);
                }
    }

    /** Pull one block loose right now and return the flying entity, or null. */
    public static FallingBlockEntity launch(ServerLevel level, BlockPos pos, Vec3 velocity) {
        if (DEBRIS.size() >= ArcaneRelics.MAX_DEBRIS.get() || !canBreak(level, pos)) return null;
        BlockState s = level.getBlockState(pos);
        if (s.getRenderShape() != RenderShape.MODEL || !s.getFluidState().isEmpty()) return null;
        FallingBlockEntity f = FallingBlockEntity.fall(level, pos, s);
        f.dropItem = false;
        f.setDeltaMovement(velocity);
        f.hurtMarked = true;
        DEBRIS.add(f);
        return f;
    }

    public static void bridge(ServerLevel level, BlockPos pos, BlockState glass, int ticks) {
        if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, glass, 3);
            BRIDGE.put(pos.immutable(), ticks);
            bridgeLevel = level;
        }
    }

    public static void tick() {
        DEBRIS.removeIf(f -> f.isRemoved());
        for (int i = 0; i < BLOCKS_PER_TICK && !QUEUE.isEmpty(); i++) {
            Job j = QUEUE.poll();
            if (!canBreak(j.level(), j.pos())) continue;
            if (j.fling() != null && launch(j.level(), j.pos(), j.fling()) != null) continue;
            BlockState s = j.level().getBlockState(j.pos());
            if (j.level().random.nextInt(14) == 0) j.level().levelEvent(2001, j.pos(), net.minecraft.world.level.block.Block.getId(s));
            j.level().setBlock(j.pos(), s.getFluidState().createLegacyBlock(), 3);
        }
        for (Iterator<Map.Entry<BlockPos, Integer>> it = BRIDGE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Integer> e = it.next();
            e.setValue(e.getValue() - 1);
            if (e.getValue() <= 0) {
                if (bridgeLevel.getBlockState(e.getKey()).is(net.minecraft.world.level.block.Blocks.LIGHT_BLUE_STAINED_GLASS))
                    bridgeLevel.removeBlock(e.getKey(), false);
                it.remove();
            }
        }
    }

    public static void clear() {
        for (BlockPos p : BRIDGE.keySet()) bridgeLevel.removeBlock(p, false);
        BRIDGE.clear();
        QUEUE.clear();
        DEBRIS.clear();
    }
}
