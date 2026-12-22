package com.abyssalvoyage.core;

import com.abyssalvoyage.registry.ModBlocks;
import com.abyssalvoyage.ship.phys.ShipGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A packed ship: a dense grid of block states plus the helm (steering wheel) cell and the bow direction.
 * Local coordinates are cell indices; the grid is kept in the orientation the ship was built in.
 */
public final class ShipBlueprint {
    public static final int MAX_BLOCKS = 6000;
    public static final int MAX_DIM = 64;

    private final String name;
    private final int sx, sy, sz;
    private final BlockState[] cells;
    private final float[] hp;
    private int forwardAxis;
    private int helm;
    private ShipGrid grid;
    private float maxHp;

    public ShipBlueprint(String name, int sx, int sy, int sz, BlockState[] cells, int forwardAxis, int helm) {
        this.name = (name == null || name.isBlank()) ? "Custom Vessel" : name.trim();
        this.sx = sx; this.sy = sy; this.sz = sz;
        this.cells = cells;
        this.forwardAxis = forwardAxis;
        this.helm = helm;
        this.hp = new float[cells.length];
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] != null) {
                hp[i] = hpOf(cells[i]);
                if (hp[i] < 1e8f) maxHp += hp[i];
            }
        }
    }

    // ------------------------------------------------------------------ construction

    /** Builds a blueprint from absolute positions. Bounds are computed from the given blocks. */
    public static ShipBlueprint fromBlocks(String name, Map<BlockPos, BlockState> blocks, int forwardAxis) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : blocks.keySet()) {
            minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY()); maxY = Math.max(maxY, p.getY());
            minZ = Math.min(minZ, p.getZ()); maxZ = Math.max(maxZ, p.getZ());
        }
        int sx = maxX - minX + 1, sy = maxY - minY + 1, sz = maxZ - minZ + 1;
        BlockState[] cells = new BlockState[sx * sy * sz];
        int helm = -1;
        for (Map.Entry<BlockPos, BlockState> e : blocks.entrySet()) {
            BlockPos p = e.getKey();
            int i = (p.getX() - minX) + sx * ((p.getZ() - minZ) + sz * (p.getY() - minY));
            cells[i] = e.getValue();
            if (e.getValue().is(ModBlocks.STEERING_WHEEL.get()) && helm < 0) helm = i;
        }
        return new ShipBlueprint(name, sx, sy, sz, cells, forwardAxis, helm);
    }

    public static ShipBlueprint createStarterRaft() {
        BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
        java.util.HashMap<BlockPos, BlockState> m = new java.util.HashMap<>();
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 7; z++) {
                m.put(new BlockPos(x, 0, z), planks);
                if (x == 0 || x == 4 || z == 0 || z == 6) m.put(new BlockPos(x, 1, z), planks);
            }
        m.put(new BlockPos(2, 1, 1), ModBlocks.STEERING_WHEEL.get().defaultBlockState()
                .setValue(com.abyssalvoyage.block.SteeringWheelBlock.FACING, net.minecraft.core.Direction.NORTH));
        return fromBlocks("Oak Skiff", m, 2);
    }

    // ------------------------------------------------------------------ accessors

    public String getName() { return name; }
    public int sx() { return sx; }
    public int sy() { return sy; }
    public int sz() { return sz; }
    public int forwardAxis() { return forwardAxis; }
    public int helmIndex() { return helm; }
    public BlockState stateAt(int i) { return cells[i]; }
    public BlockState[] cells() { return cells; }
    public int idx(int x, int y, int z) { return x + sx * (z + sz * y); }
    public float maxHp() { return maxHp; }

    public BlockPos cellPos(int i) {
        int layer = sx * sz;
        int y = i / layer;
        int rem = i - y * layer;
        int z = rem / sx;
        return new BlockPos(rem - z * sx, y, z);
    }

    public int count() {
        int n = 0;
        for (BlockState s : cells) if (s != null) n++;
        return n;
    }

    public float hullHp() {
        float h = 0;
        for (int i = 0; i < cells.length; i++) if (cells[i] != null && hp[i] < 1e8f) h += hp[i];
        return h;
    }

    public float cellHp(int i) { return hp[i]; }

    /** Applies damage; returns true if the cell broke. */
    public boolean damageCell(int i, float amount) {
        if (cells[i] == null || hp[i] > 1e8f) return false;
        hp[i] -= amount;
        return hp[i] <= 0;
    }

    public void removeCell(int i) {
        cells[i] = null;
        hp[i] = 0;
        if (grid != null) {
            grid.clear(i);
            grid.finish();
        }
        if (i == helm) helm = -1;
    }

    public ShipGrid grid() {
        if (grid == null) {
            ShipGrid g = new ShipGrid(sx, sy, sz);
            for (int i = 0; i < cells.length; i++) {
                BlockState s = cells[i];
                if (s == null) continue;
                BlockPos p = cellPos(i);
                float[] props = physics(s);
                g.set(p.getX(), p.getY(), p.getZ(), props[0], props[1], props[2] > 0.5f);
            }
            g.forwardAxis = forwardAxis;
            g.helm = helm;
            g.finish();
            grid = g;
        }
        return grid;
    }

    // ------------------------------------------------------------------ block physics

    /** mass, displacement, barrier(1/0) */
    public static float[] physics(BlockState s) {
        double vol = 0;
        try {
            for (AABB b : s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) {
                vol += (b.maxX - b.minX) * (b.maxY - b.minY) * (b.maxZ - b.minZ);
            }
        } catch (Throwable ignored) {
            vol = 1.0;
        }
        if (vol < 0.12) vol = 0.12;
        if (vol > 1.0) vol = 1.0;
        float density = density(s);
        boolean barrier = vol >= 0.45;
        return new float[]{(float) (density * vol), (float) vol, barrier ? 1f : 0f};
    }

    public static float density(BlockState s) {
        if (s.is(ModBlocks.BUOYANCY_CRATE.get())) return 0.08f;
        if (s.is(ModBlocks.STEERING_WHEEL.get())) return 0.4f;
        if (s.is(BlockTags.LEAVES)) return 0.15f;
        if (s.is(BlockTags.WOOL) || s.is(BlockTags.WOOL_CARPETS)) return 0.25f;
        if (s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS) || s.is(BlockTags.WOODEN_SLABS)
                || s.is(BlockTags.WOODEN_STAIRS) || s.is(BlockTags.WOODEN_FENCES)
                || s.is(BlockTags.WOODEN_DOORS) || s.is(BlockTags.WOODEN_TRAPDOORS)) return 0.6f;
        SoundType t = s.getSoundType();
        if (t == SoundType.WOOD || t == SoundType.BAMBOO || t == SoundType.CHERRY_WOOD) return 0.6f;
        if (t == SoundType.METAL || t == SoundType.ANVIL || t == SoundType.COPPER || t == SoundType.NETHERITE_BLOCK
                || t == SoundType.CHAIN || t == SoundType.LANTERN) return 5.5f;
        if (t == SoundType.GLASS) return 1.0f;
        if (t == SoundType.STONE || t == SoundType.DEEPSLATE || t == SoundType.DEEPSLATE_BRICKS
                || t == SoundType.TUFF || t == SoundType.BASALT || t == SoundType.NETHER_BRICKS) return 2.2f;
        if (t == SoundType.SAND || t == SoundType.GRAVEL || t == SoundType.GRASS || t == SoundType.ROOTED_DIRT) return 1.6f;
        return 0.8f;
    }

    public static float hpOf(BlockState s) {
        if (s.is(ModBlocks.STEERING_WHEEL.get())) return 1e9f;
        float hardness;
        try {
            hardness = s.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (Throwable t) {
            hardness = 2f;
        }
        if (hardness < 0) return 1e9f;
        return 4.0f + hardness * 4.0f;
    }

    // ------------------------------------------------------------------ NBT

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Name", name);
        tag.putInt("SX", sx); tag.putInt("SY", sy); tag.putInt("SZ", sz);
        tag.putInt("Forward", forwardAxis);
        tag.putInt("Helm", helm);
        List<BlockState> palette = new ArrayList<>();
        int[] data = new int[cells.length];
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == null) continue;
            int p = palette.indexOf(cells[i]);
            if (p < 0) { p = palette.size(); palette.add(cells[i]); }
            data[i] = p + 1;
        }
        ListTag pl = new ListTag();
        for (BlockState s : palette) pl.add(NbtUtils.writeBlockState(s));
        tag.put("Palette", pl);
        tag.putIntArray("Cells", data);
        return tag;
    }

    public static ShipBlueprint load(CompoundTag tag) {
        if (tag == null || !tag.contains("Cells", Tag.TAG_INT_ARRAY)) return createStarterRaft();
        int sx = tag.getInt("SX"), sy = tag.getInt("SY"), sz = tag.getInt("SZ");
        int[] data = tag.getIntArray("Cells");
        if (sx <= 0 || sy <= 0 || sz <= 0 || data.length != sx * sy * sz) return createStarterRaft();
        ListTag pl = tag.getList("Palette", Tag.TAG_COMPOUND);
        List<BlockState> palette = new ArrayList<>();
        for (int i = 0; i < pl.size(); i++) {
            BlockState st = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), pl.getCompound(i));
            palette.add(st);
        }
        BlockState[] cells = new BlockState[data.length];
        for (int i = 0; i < data.length; i++) {
            if (data[i] > 0 && data[i] <= palette.size()) cells[i] = palette.get(data[i] - 1);
        }
        return new ShipBlueprint(tag.getString("Name"), sx, sy, sz, cells, tag.getInt("Forward"), tag.getInt("Helm"));
    }
}
