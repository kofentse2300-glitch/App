package com.abyssalvoyage.ship;

import com.abyssalvoyage.block.SteeringWheelBlock;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.item.ShipItem;
import com.abyssalvoyage.registry.ModBlocks;
import com.abyssalvoyage.registry.ModEntities;
import com.abyssalvoyage.worldgen.OceanWorldEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-side logic for turning built structures into packed ships and launching them. */
public final class ShipBuilder {
    /** A player's current wrench selection. */
    public record Selection(BlockPos anchor, BlockPos min, BlockPos max) {}

    public record Result(boolean ok, String message, int blocks) {}

    private static final Map<UUID, Selection> SELECTIONS = new ConcurrentHashMap<>();

    private ShipBuilder() {}

    public static Selection getSelection(ServerPlayer p) { return SELECTIONS.get(p.getUUID()); }
    public static void setSelection(ServerPlayer p, Selection s) { SELECTIONS.put(p.getUUID(), s); }
    public static void clearSelection(ServerPlayer p) { SELECTIONS.remove(p.getUUID()); }

    /** Blocks that are natural terrain or scenery and never part of a ship by default. */
    public static boolean isTerrainOrEmpty(BlockState st) {
        if (st.isAir() || st.getBlock() instanceof LiquidBlock) return true;
        if (st.is(Blocks.BEDROCK) || st.is(Blocks.BARRIER)) return true;
        if (st.is(BlockTags.DIRT) || st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD)
                || st.is(BlockTags.TERRACOTTA) || st.is(Blocks.GRAVEL) || st.is(Blocks.CLAY)
                || st.is(Blocks.DEEPSLATE) || st.is(Blocks.SANDSTONE)) return true;
        if (st.is(BlockTags.LEAVES) || st.is(BlockTags.FLOWERS) || st.is(BlockTags.SAPLINGS)) return true;
        return st.canBeReplaced() && !st.is(ModBlocks.STEERING_WHEEL.get());
    }

    private static boolean candidate(BlockState st, boolean skipTerrain) {
        if (st.isAir() || st.getBlock() instanceof LiquidBlock) return false;
        if (st.is(Blocks.BEDROCK) || st.is(Blocks.BARRIER)) return false;
        if (st.hasBlockEntity()) return false;
        return !(skipTerrain && isTerrainOrEmpty(st));
    }

    /** Flood fill (26-connectivity) from a clicked block over non-terrain blocks. */
    public static Selection autoDetect(ServerLevel level, BlockPos start) {
        if (!candidate(level.getBlockState(start), true)) {
            return new Selection(start, start, start);
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        int minX = start.getX(), maxX = minX, minY = start.getY(), maxY = minY, minZ = start.getZ(), maxZ = minZ;
        while (!queue.isEmpty() && seen.size() < ShipBlueprint.MAX_BLOCKS) {
            BlockPos cur = queue.poll();
            minX = Math.min(minX, cur.getX()); maxX = Math.max(maxX, cur.getX());
            minY = Math.min(minY, cur.getY()); maxY = Math.max(maxY, cur.getY());
            minZ = Math.min(minZ, cur.getZ()); maxZ = Math.max(maxZ, cur.getZ());
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos n = cur.offset(dx, dy, dz);
                        if (seen.contains(n)) continue;
                        if (Math.abs(n.getX() - start.getX()) > 40 || Math.abs(n.getZ() - start.getZ()) > 40
                                || Math.abs(n.getY() - start.getY()) > 30) continue;
                        if (!candidate(level.getBlockState(n), true)) continue;
                        seen.add(n);
                        queue.add(n);
                    }
        }
        return new Selection(start, new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ));
    }

    public static int countBlocks(ServerLevel level, BlockPos min, BlockPos max, boolean skipTerrain) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            if (candidate(level.getBlockState(p), skipTerrain)) n++;
        }
        return n;
    }

    private static int axisOf(Direction d) {
        return switch (d) {
            case EAST -> 0;
            case WEST -> 1;
            case SOUTH -> 2;
            default -> 3;
        };
    }

    private record Prepared(ShipBlueprint bp, Set<BlockPos> toRemove, String error) {}

    private static Prepared prepare(ServerPlayer sp, BlockPos anchor, BlockPos a, BlockPos b, String name,
                                    boolean connectedOnly, boolean skipTerrain) {
        ServerLevel level = sp.serverLevel();
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        if (max.getX() - min.getX() >= ShipBlueprint.MAX_DIM || max.getY() - min.getY() >= ShipBlueprint.MAX_DIM
                || max.getZ() - min.getZ() >= ShipBlueprint.MAX_DIM) {
            return new Prepared(null, null, "The selection is too big (max " + ShipBlueprint.MAX_DIM + " blocks per side).");
        }
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            BlockState st = level.getBlockState(p);
            if (!candidate(st, skipTerrain)) continue;
            blocks.put(p.immutable(), st);
        }
        if (connectedOnly && !blocks.isEmpty()) {
            BlockPos start = blocks.containsKey(anchor) ? anchor : nearest(blocks, anchor);
            Set<BlockPos> seen = new HashSet<>();
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            q.add(start);
            seen.add(start);
            while (!q.isEmpty()) {
                BlockPos cur = q.poll();
                for (int dx = -1; dx <= 1; dx++)
                    for (int dy = -1; dy <= 1; dy++)
                        for (int dz = -1; dz <= 1; dz++) {
                            BlockPos n = cur.offset(dx, dy, dz);
                            if (blocks.containsKey(n) && seen.add(n)) q.add(n);
                        }
            }
            blocks.keySet().retainAll(seen);
        }
        if (blocks.isEmpty()) {
            return new Prepared(null, null, "No ship blocks in the selection. Build your boat, then right-click one of its blocks.");
        }
        if (blocks.size() > ShipBlueprint.MAX_BLOCKS) {
            return new Prepared(null, null, "Too many blocks (" + blocks.size() + "). The limit is " + ShipBlueprint.MAX_BLOCKS + ".");
        }
        Map<BlockPos, BlockState> cleaned = new HashMap<>();
        for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
            BlockState st = e.getValue();
            if (st.hasProperty(BlockStateProperties.WATERLOGGED)) st = st.setValue(BlockStateProperties.WATERLOGGED, false);
            cleaned.put(e.getKey(), st);
        }
        Direction bow = sp.getDirection();
        BlockPos wheelPos = null;
        for (Map.Entry<BlockPos, BlockState> e : cleaned.entrySet()) {
            if (e.getValue().is(ModBlocks.STEERING_WHEEL.get())) { wheelPos = e.getKey(); break; }
        }
        if (wheelPos == null) {
            wheelPos = findWheelSpot(cleaned.keySet(), bow);
            cleaned.put(wheelPos, ModBlocks.STEERING_WHEEL.get().defaultBlockState()
                    .setValue(SteeringWheelBlock.FACING, bow.getOpposite()));
        }
        ShipBlueprint bp = ShipBlueprint.fromBlocks(name, cleaned, axisOf(bow));
        return new Prepared(bp, blocks.keySet(), null);
    }

    /** Preview of what packing would produce. verdict: 0 floats, 1 sinks, 2 invalid. */
    public record Estimate(int blocks, double mass, int verdict, double draft, String message) {}

    public static Estimate estimate(ServerPlayer sp, BlockPos anchor, BlockPos a, BlockPos b,
                                    boolean connectedOnly, boolean skipTerrain) {
        Prepared pr = prepare(sp, anchor, a, b, "Preview", connectedOnly, skipTerrain);
        if (pr.error() != null) return new Estimate(0, 0, 2, 0, pr.error());
        var grid = pr.bp().grid();
        double wl = grid.estimateWaterline();
        if (Double.isNaN(wl)) return new Estimate(pr.bp().count(), grid.totalMass, 1, 0, "Too heavy: this will sink. Add more hull volume or lighter blocks.");
        return new Estimate(pr.bp().count(), grid.totalMass, 0, wl, "Seaworthy: floats with a draft of " + String.format("%.1f", wl) + " blocks.");
    }

    /** Packs the blocks inside the box. connectedOnly keeps just the blocks touching the anchor. */
    public static Result pack(ServerPlayer sp, BlockPos anchor, BlockPos a, BlockPos b, String name,
                              boolean connectedOnly, boolean skipTerrain) {
        ServerLevel level = sp.serverLevel();
        Prepared pr = prepare(sp, anchor, a, b, name, connectedOnly, skipTerrain);
        if (pr.error() != null) return new Result(false, pr.error(), 0);
        ShipBlueprint bp = pr.bp();
        for (BlockPos p : pr.toRemove()) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        ItemStack item = ShipItem.createFromBlueprint(bp);
        if (!sp.getInventory().add(item)) sp.drop(item, false);
        clearSelection(sp);
        return new Result(true, bp.getName() + " packed: " + bp.count() + " blocks incl. the steering wheel.", bp.count());
    }

    private static BlockPos nearest(Map<BlockPos, BlockState> blocks, BlockPos to) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : blocks.keySet()) {
            double d = p.distSqr(to);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    /** Wheel goes on top of the stern-most deck column nearest the centre line. */
    static BlockPos findWheelSpot(Set<BlockPos> cells, Direction bow) {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : cells) {
            minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
            minZ = Math.min(minZ, p.getZ()); maxZ = Math.max(maxZ, p.getZ());
        }
        double cx = (minX + maxX) / 2.0, cz = (minZ + maxZ) / 2.0;
        Direction stern = bow.getOpposite();
        // depth along the stern direction: larger means closer to the stern
        BlockPos best = null;
        double bestScore = -Double.MAX_VALUE;
        Map<Long, Integer> tops = new HashMap<>();
        for (BlockPos p : cells) {
            long key = ((long) p.getX() << 32) ^ (p.getZ() & 0xffffffffL);
            tops.merge(key, p.getY(), Math::max);
        }
        for (Map.Entry<Long, Integer> e : tops.entrySet()) {
            int x = (int) (e.getKey() >> 32);
            int z = (int) (long) e.getKey();
            double along = (x - cx) * stern.getStepX() + (z - cz) * stern.getStepZ();
            double lateral = Math.abs((x - cx) * stern.getStepZ() - (z - cz) * stern.getStepX());
            double score = along * 3.0 - lateral * 2.0 + e.getValue() * 0.01;
            if (score > bestScore) {
                bestScore = score;
                best = new BlockPos(x, e.getValue() + 1, z);
            }
        }
        BlockPos wheel = best;
        while (cells.contains(wheel)) wheel = wheel.above();
        return wheel;
    }

    // --------------------------------------------------------------------------------- launching

    /** Spawns the ship from a blueprint floating at its static waterline. Returns the entity or null. */
    public static CustomShipEntity launch(ServerLevel level, ShipBlueprint bp, double x, double z, float playerYaw) {
        CustomShipEntity ship = ModEntities.CUSTOM_SHIP.get().create(level);
        if (ship == null) return null;
        double t = level.getGameTime();
        double surface = OceanWeatherEngine.sampleWaveHeight(x, z, t, OceanWorldEvents.getCurrentWeather());
        ship.initFromBlueprint(bp, x, surface, z, playerYaw);
        level.addFreshEntity(ship);
        return ship;
    }
}
