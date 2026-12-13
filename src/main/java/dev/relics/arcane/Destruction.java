package dev.relics.arcane;

import dev.relics.arcane.block.SlicedBlock;
import dev.relics.arcane.block.SlicedBlockEntity;
import dev.relics.arcane.entity.FragmentEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
    private static final List<FragmentEntity> PIECES = new ArrayList<>();

    private record Rubble(ServerLevel level, BlockPos pos, BlockState state) {}
    private static final ArrayDeque<Rubble> RUBBLE = new ArrayDeque<>();

    /** Drop a block from a landed body onto whatever is below this spot. */
    public static void settle(ServerLevel level, BlockPos pos, BlockState state) {
        RUBBLE.add(new Rubble(level, pos, state));
    }

    private static void placeRubble() {
        for (int i = 0; i < 350 && !RUBBLE.isEmpty(); i++) {
            Rubble r = RUBBLE.poll();
            BlockPos p = r.pos();
            if (!r.level().isLoaded(p)) continue;
            for (int k = 0; k < 4 && !r.level().getBlockState(p).canBeReplaced(); k++) p = p.above();
            for (int k = 0; k < 30 && p.getY() > r.level().getMinBuildHeight() && r.level().getBlockState(p.below()).canBeReplaced(); k++) p = p.below();
            if (r.level().getBlockState(p).canBeReplaced()) r.level().setBlock(p, r.state(), 2 | 16);
        }
    }

    public static int pieceCount() { return PIECES.size(); }

    private static boolean roomForPieces(int n) { return PIECES.size() + n <= ArcaneRelics.MAX_PIECES.get(); }

    private static boolean looksSolid(BlockState s) { return s.getRenderShape() == RenderShape.MODEL && s.getFluidState().isEmpty(); }

    private static void piece(ServerLevel level, BlockState s, Vec3 centre, float w, float h, float d, Vec3 v) {
        if (roomForPieces(1)) PIECES.add(FragmentEntity.spawn(level, s, centre, w, h, d, v));
    }

    private static Vec3 jitter(ServerLevel level, double a) {
        return new Vec3((level.random.nextDouble() - .5) * a, level.random.nextDouble() * a * .6, (level.random.nextDouble() - .5) * a);
    }

    /** Break one block into halves, quarter beams or eight small cubes that carry the given velocity. */
    public static void burst(ServerLevel level, BlockPos pos, BlockState s, Vec3 velocity) {
        if (!looksSolid(s)) return;
        int kind = level.random.nextInt(10);
        int nx = kind < 2 ? 2 : 1, ny = kind < 2 ? 2 : (kind < 7 ? 2 : 1), nz = kind < 2 ? 2 : (kind >= 4 ? 2 : 1);
        if (!roomForPieces(nx * ny * nz)) return;
        float w = 1f / nx, h = 1f / ny, d = 1f / nz;
        for (int i = 0; i < nx; i++)
            for (int j = 0; j < ny; j++)
                for (int k = 0; k < nz; k++) {
                    Vec3 off = new Vec3((i + .5) * w - .5, (j + .5) * h - .5, (k + .5) * d - .5);
                    piece(level, s, Vec3.atCenterOf(pos).add(off), w, h, d, velocity.add(off.scale(.22)).add(jitter(level, .1)));
                }
    }

    /**
     * Cut a block in two across the given side. The half on the far side stays in the world,
     * the half on the cutSide breaks off. Returns true if something was cut.
     */
    public static boolean slice(ServerLevel level, BlockPos pos, Direction cutSide, Vec3 push) {
        if (!canBreak(level, pos)) return false;
        BlockState s = level.getBlockState(pos);
        if (s.is(ArcaneRelics.SLICED.get())) {          // cutting a half again destroys it
            BlockState o = level.getBlockEntity(pos) instanceof SlicedBlockEntity be ? be.original() : null;
            level.removeBlock(pos, false);
            if (o != null) burst(level, pos, o, push);
            return true;
        }
        if (!looksSolid(s) || !(s.isCollisionShapeFullBlock(level, pos) || s.is(net.minecraft.tags.BlockTags.LEAVES))) {
            shatter(level, pos, push);
            return true;
        }
        BlockState half = ArcaneRelics.SLICED.get().defaultBlockState().setValue(SlicedBlock.KEPT, cutSide.getOpposite());
        level.setBlock(pos, half, 3);
        if (level.getBlockEntity(pos) instanceof SlicedBlockEntity be) be.setOriginal(s);
        Vec3 n = Vec3.atLowerCornerOf(cutSide.getNormal());
        Direction.Axis axis = cutSide.getAxis();
        piece(level, s, Vec3.atCenterOf(pos).add(n.scale(.27)),
                axis == Direction.Axis.X ? .5f : 1f, axis == Direction.Axis.Y ? .5f : 1f, axis == Direction.Axis.Z ? .5f : 1f,
                push.add(n.scale(.12)).add(jitter(level, .08)));
        return true;
    }

    /** After a sideways cut, whatever stood on the cut falls down. Tall masses (hills) stay put. */
    public static void collapse(ServerLevel level, BlockPos cut, Vec3 push) {
        int n = 0;
        while (n <= 12 && canBreak(level, cut.above(n + 1))) n++;
        if (n > 12) return;
        for (int i = 1; i <= n; i++) {
            BlockPos p = cut.above(i);
            BlockState s = level.getBlockState(p);
            level.removeBlock(p, false);
            if (looksSolid(s)) piece(level, s, Vec3.atCenterOf(p), .96f, .96f, .96f, push.scale(.5).add(jitter(level, .06)));
        }
    }

    public static boolean canBreak(ServerLevel level, BlockPos pos) {
        if (!ArcaneRelics.GRIEFING.get() || !level.isLoaded(pos)) return false;
        BlockState s = level.getBlockState(pos);
        if (s.is(ArcaneRelics.SLICED.get())) return true;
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
        PIECES.removeIf(f -> f.isRemoved());
        placeRubble();
        for (int i = 0; i < BLOCKS_PER_TICK && !QUEUE.isEmpty(); i++) {
            Job j = QUEUE.poll();
            if (!canBreak(j.level(), j.pos())) continue;
            BlockState s = j.level().getBlockState(j.pos());
            BlockState shown = j.level().getBlockEntity(j.pos()) instanceof SlicedBlockEntity be ? be.original() : s;
            if (j.level().random.nextInt(14) == 0) j.level().levelEvent(2001, j.pos(), net.minecraft.world.level.block.Block.getId(shown));
            j.level().setBlock(j.pos(), s.getFluidState().createLegacyBlock(), 3);
            // flung blocks always break into pieces; some of the rest crumble and roll away too
            if (j.fling() != null) burst(j.level(), j.pos(), shown, j.fling());
            else if (j.level().random.nextInt(5) == 0) burst(j.level(), j.pos(), shown, jitter(j.level(), .3));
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
        PIECES.clear();
        RUBBLE.clear();
    }
}
