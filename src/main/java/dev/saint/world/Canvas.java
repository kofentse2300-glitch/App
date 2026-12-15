package dev.saint.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Draws into one chunk only; every structure is drawn in full for each chunk it touches, clipped to that chunk. */
public final class Canvas {
    public final ChunkAccess chunk;
    public final int x0, z0, x1, z1, minY, maxY;
    public double decay;   // chance a placed solid block is left out (ruins)
    public int salt;
    private final BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

    public Canvas(ChunkAccess chunk) {
        this.chunk = chunk;
        x0 = chunk.getPos().getMinBlockX();
        z0 = chunk.getPos().getMinBlockZ();
        x1 = x0 + 15;
        z1 = z0 + 15;
        minY = chunk.getMinBuildHeight();
        maxY = chunk.getMaxBuildHeight();
    }

    public boolean near(double x, double z, double r) {
        return x + r >= x0 && x - r <= x1 && z + r >= z0 && z - r <= z1;
    }

    public boolean inside(int x, int z) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1;
    }

    public void set(int x, int y, int z, BlockState s) {
        if (x < x0 || x > x1 || z < z0 || z > z1 || y < minY || y >= maxY) return;
        if (decay > 0 && !s.isAir() && Sites.rnd(x + salt, z, y * 7 + 3) < decay) return;
        chunk.setBlockState(mp.set(x, y, z), s, false);
    }

    public void set(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    /** Ignores decay: for ground, floors and anything that must always be there. */
    public void solid(int x, int y, int z, BlockState s) {
        if (x < x0 || x > x1 || z < z0 || z > z1 || y < minY || y >= maxY) return;
        chunk.setBlockState(mp.set(x, y, z), s, false);
    }

    public BlockState get(int x, int y, int z) {
        if (!inside(x, z) || y < minY || y >= maxY) return Blocks.AIR.defaultBlockState();
        return chunk.getBlockState(mp.set(x, y, z));
    }

    public void box(int ax, int ay, int az, int bx, int by, int bz, BlockState s) {
        int xa = Math.max(Math.min(ax, bx), x0), xb = Math.min(Math.max(ax, bx), x1);
        int za = Math.max(Math.min(az, bz), z0), zb = Math.min(Math.max(az, bz), z1);
        if (xa > xb || za > zb) return;
        int ya = Math.max(Math.min(ay, by), minY), yb = Math.min(Math.max(ay, by), maxY - 1);
        for (int x = xa; x <= xb; x++)
            for (int z = za; z <= zb; z++)
                for (int y = ya; y <= yb; y++) set(x, y, z, s);
    }

    public void box(int ax, int ay, int az, int bx, int by, int bz, Block b) {
        box(ax, ay, az, bx, by, bz, b.defaultBlockState());
    }

    public void air(int ax, int ay, int az, int bx, int by, int bz) {
        int xa = Math.max(Math.min(ax, bx), x0), xb = Math.min(Math.max(ax, bx), x1);
        int za = Math.max(Math.min(az, bz), z0), zb = Math.min(Math.max(az, bz), z1);
        if (xa > xb || za > zb) return;
        BlockState a = Blocks.AIR.defaultBlockState();
        for (int x = xa; x <= xb; x++)
            for (int z = za; z <= zb; z++)
                for (int y = Math.max(Math.min(ay, by), minY); y <= Math.min(Math.max(ay, by), maxY - 1); y++)
                    chunk.setBlockState(mp.set(x, y, z), a, false);
    }

    /** a hollow rectangular shell. */
    public void shell(int ax, int ay, int az, int bx, int by, int bz, BlockState s) {
        box(ax, ay, az, bx, by, az, s);
        box(ax, ay, bz, bx, by, bz, s);
        box(ax, ay, az, ax, by, bz, s);
        box(bx, ay, az, bx, by, bz, s);
    }

    public void disc(int cx, int cz, double r, int y, BlockState s) {
        if (!near(cx, cz, r + 1)) return;
        int xa = Math.max((int) Math.floor(cx - r), x0), xb = Math.min((int) Math.ceil(cx + r), x1);
        int za = Math.max((int) Math.floor(cz - r), z0), zb = Math.min((int) Math.ceil(cz + r), z1);
        for (int x = xa; x <= xb; x++)
            for (int z = za; z <= zb; z++)
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) <= r * r) set(x, y, z, s);
    }

    public void cyl(int cx, int cz, double r, int ya, int yb, BlockState s) {
        if (!near(cx, cz, r + 1)) return;
        for (int y = ya; y <= yb; y++) disc(cx, cz, r, y, s);
    }

    /** thin ring (wall of a round tower). */
    public void ring(int cx, int cz, double r, int ya, int yb, BlockState s) {
        if (!near(cx, cz, r + 2)) return;
        int xa = Math.max((int) Math.floor(cx - r - 1), x0), xb = Math.min((int) Math.ceil(cx + r + 1), x1);
        int za = Math.max((int) Math.floor(cz - r - 1), z0), zb = Math.min((int) Math.ceil(cz + r + 1), z1);
        for (int x = xa; x <= xb; x++)
            for (int z = za; z <= zb; z++) {
                double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                if (d <= r && d > r - 1.2)
                    for (int y = ya; y <= yb; y++) set(x, y, z, s);
            }
    }

    public void sphere(int cx, int cy, int cz, double r, BlockState s, boolean hollow) {
        if (!near(cx, cz, r + 1)) return;
        int xa = Math.max((int) Math.floor(cx - r), x0), xb = Math.min((int) Math.ceil(cx + r), x1);
        int za = Math.max((int) Math.floor(cz - r), z0), zb = Math.min((int) Math.ceil(cz + r), z1);
        for (int x = xa; x <= xb; x++)
            for (int z = za; z <= zb; z++)
                for (int y = (int) (cy - r); y <= cy + r; y++) {
                    double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz));
                    if (d <= r && (!hollow || d > r - 1.5)) set(x, y, z, s);
                }
    }

    public static BlockState stair(Block b, Direction facing, boolean top) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }
}
