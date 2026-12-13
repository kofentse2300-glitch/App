package dev.relics.arcane;

import dev.relics.arcane.block.SlicedBlockEntity;
import dev.relics.arcane.entity.SeveredEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Finds everything that a cut separated from the ground and turns it into one moving body. */
public final class Sever {
    private static final int HEIGHT = 40, SEARCH = 6000;

    public static int sever(ServerLevel level, Player owner, Vec3 origin, Vec3 forward, Vec3 side, Vec3 normal,
                            double half, double length) {
        Vec3 f = forward.normalize();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        List<BlockPos> found = new ArrayList<>();

        // seeds: the layer of blocks directly above the blade's path
        for (double a = 0; a <= length; a += 0.7)
            for (double w = -half; w <= half; w += 0.7) {
                BlockPos p = BlockPos.containing(origin.add(f.scale(a)).add(side.scale(w)).add(normal.scale(1.0)));
                if (seen.add(p) && inside(p, origin, f, side, normal, half, length) && Destruction.canBreak(level, p)) open.add(p);
            }
        while (!open.isEmpty() && found.size() < SEARCH) {
            BlockPos p = open.poll();
            found.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.add(n) && inside(n, origin, f, side, normal, half, length) && Destruction.canBreak(level, n)) open.add(n);
            }
        }
        if (Boolean.getBoolean("arcane.selftest"))
            org.apache.logging.log4j.LogManager.getLogger().info("SELFTEST DEBUG sever origin={} f={} side={} normal={} half={} len={} found={}",
                    origin, f, side, normal, half, length, found.size());
        if (found.isEmpty()) return 0;

        // downhill along the cut; a level cut carries the top the way the blade was travelling
        Vec3 down = new Vec3(0, -1, 0);
        Vec3 slide = down.subtract(normal.scale(down.dot(normal)));
        if (slide.length() < 0.15) slide = new Vec3(f.x, 0, f.z);
        slide = slide.normalize();

        found.sort(Comparator.comparingInt((BlockPos p) -> p.getY()));
        int keep = Math.min(found.size(), ArcaneRelics.MAX_SLAB.get());
        BlockPos base = found.get(0);
        List<BlockPos> offsets = new ArrayList<>(keep);
        List<BlockState> states = new ArrayList<>(keep);
        for (int i = 0; i < keep; i++) {
            BlockPos p = found.get(i);
            BlockState s = level.getBlockState(p);
            if (level.getBlockEntity(p) instanceof SlicedBlockEntity be) s = be.original();
            if (s.hasProperty(LeavesBlock.PERSISTENT)) s = s.setValue(LeavesBlock.PERSISTENT, true);
            offsets.add(p.subtract(base));
            states.add(s);
        }
        for (int i = 0; i < keep; i++) level.setBlock(found.get(i), Blocks.AIR.defaultBlockState(), 2 | 16);
        for (int i = keep; i < found.size(); i++) Destruction.shatter(level, found.get(i), null);
        SeveredEntity.spawn(level, owner, base, offsets, states, slide, f);
        return keep;
    }

    private static boolean inside(BlockPos p, Vec3 origin, Vec3 f, Vec3 side, Vec3 normal, double half, double length) {
        Vec3 r = Vec3.atCenterOf(p).subtract(origin);
        double up = r.dot(normal);
        return up > 0.5 && up < HEIGHT && Math.abs(r.dot(side)) <= half && r.dot(f) >= -1 && r.dot(f) <= length;
    }
}
