package com.manhuntmod.block;

import com.manhuntmod.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CarvedBlockEntity extends BlockEntity {
    public static final int RES = 16;
    private BlockState originalState = Blocks.STONE.defaultBlockState();
    private final long[] voxels = new long[64];

    private VoxelShape cachedShape;
    private List<RenderQuad> cachedQuads;
    private boolean renderDirty = true;
    public Object[] clientSprites;
    public float[] clientTints;

    public record RenderQuad(Direction dir, float x0, float y0, float z0, float x1, float y1, float z1, boolean interior) {}

    public CarvedBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CARVED_BLOCK_BE.get(), pos, state);
        Arrays.fill(voxels, -1L);
    }

    public void initFromState(BlockState orig) {
        this.originalState = orig;
        Arrays.fill(voxels, -1L);
        invalidateCache();
    }

    public void initWithMask(BlockState orig, long[] mask) {
        this.originalState = orig;
        System.arraycopy(mask, 0, this.voxels, 0, Math.min(mask.length, 64));
        invalidateCache();
    }

    public BlockState getOriginalState() {
        return originalState;
    }

    public long[] getVoxelsCopy() {
        return Arrays.copyOf(voxels, 64);
    }

    public void invalidateCache() {
        this.cachedShape = null;
        this.cachedQuads = null;
        this.clientSprites = null;
        this.clientTints = null;
        this.renderDirty = true;
    }

    public boolean getBit(int x, int y, int z) {
        if (x < 0 || x >= 16 || y < 0 || y >= 16 || z < 0 || z >= 16) return false;
        int idx = (y << 8) | (z << 4) | x;
        return (voxels[idx >>> 6] & (1L << (idx & 63))) != 0L;
    }

    public void setBit(int x, int y, int z, boolean solid) {
        if (x < 0 || x >= 16 || y < 0 || y >= 16 || z < 0 || z >= 16) return;
        int idx = (y << 8) | (z << 4) | x;
        long mask = 1L << (idx & 63);
        if (solid) voxels[idx >>> 6] |= mask;
        else voxels[idx >>> 6] &= ~mask;
    }

    public int countSolid() {
        int c = 0;
        for (long l : voxels) c += Long.bitCount(l);
        return c;
    }

    public float getSolidRatio() {
        return countSolid() / 4096.0F;
    }

    public boolean isEmpty() {
        for (long l : voxels) if (l != 0L) return false;
        return true;
    }

    public boolean isFull() {
        for (long l : voxels) if (l != -1L) return false;
        return true;
    }

    /** Carves a thin cylindrical line in local [0..1] block coordinates with micro-voxel radius r. */
    public int carveLine(Vec3 localA, Vec3 localB, double microRadius) {
        int removed = 0;
        double len = localA.distanceTo(localB);
        int steps = Math.max(1, (int) Math.ceil(len * 32.0));
        double r2 = microRadius * microRadius;
        int rCeil = (int) Math.ceil(microRadius);

        for (int s = 0; s <= steps; s++) {
            double t = (double) s / steps;
            double gx = (localA.x + (localB.x - localA.x) * t) * 16.0 - 0.5;
            double gy = (localA.y + (localB.y - localA.y) * t) * 16.0 - 0.5;
            double gz = (localA.z + (localB.z - localA.z) * t) * 16.0 - 0.5;

            int cx = (int) Math.round(gx);
            int cy = (int) Math.round(gy);
            int cz = (int) Math.round(gz);

            for (int dy = -rCeil; dy <= rCeil; dy++) {
                int y = cy + dy;
                if (y < 0 || y >= 16) continue;
                for (int dz = -rCeil; dz <= rCeil; dz++) {
                    int z = cz + dz;
                    if (z < 0 || z >= 16) continue;
                    for (int dx = -rCeil; dx <= rCeil; dx++) {
                        int x = cx + dx;
                        if (x < 0 || x >= 16) continue;
                        double d2 = (x - gx) * (x - gx) + (y - gy) * (y - gy) + (z - gz) * (z - gz);
                        if (d2 <= r2 && getBit(x, y, z)) {
                            setBit(x, y, z, false);
                            removed++;
                        }
                    }
                }
            }
        }
        if (removed > 0) invalidateCache();
        return removed;
    }

    public int carveSphere(Vec3 localCenter, double microRadius) {
        return carveLine(localCenter, localCenter, microRadius);
    }

    /**
     * Checks for micro-voxel islands completely disconnected from anchored block faces.
     * Returns extracted fragment masks (and removes them from this block).
     */
    public List<long[]> extractDisconnectedFragments() {
        List<long[]> detached = new ArrayList<>();
        if (level == null || isEmpty() || isFull()) return detached;

        boolean[] visited = new boolean[4096];
        ArrayDeque<Integer> queue = new ArrayDeque<>();

        boolean solidDown = isSupportNeighbor(worldPosition.below());
        boolean solidUp = isSupportNeighbor(worldPosition.above());
        boolean solidWest = isSupportNeighbor(worldPosition.west());
        boolean solidEast = isSupportNeighbor(worldPosition.east());
        boolean solidNorth = isSupportNeighbor(worldPosition.north());
        boolean solidSouth = isSupportNeighbor(worldPosition.south());

        // Seed BFS from any solid voxel touching an external solid face
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    if (!getBit(x, y, z)) continue;
                    boolean anchored = (y == 0 && solidDown)
                            || (x == 0 && solidWest) || (x == 15 && solidEast)
                            || (z == 0 && solidNorth) || (z == 15 && solidSouth);
                    if (anchored) {
                        int idx = (y << 8) | (z << 4) | x;
                        visited[idx] = true;
                        queue.add(idx);
                    }
                }
            }
        }

        // If nothing is anchored externally at all, keep one largest anchor or detach all
        while (!queue.isEmpty()) {
            int cur = queue.poll();
            int x = cur & 15;
            int z = (cur >> 4) & 15;
            int y = (cur >> 8) & 15;
            checkNeighbor(x + 1, y, z, visited, queue);
            checkNeighbor(x - 1, y, z, visited, queue);
            checkNeighbor(x, y + 1, z, visited, queue);
            checkNeighbor(x, y - 1, z, visited, queue);
            checkNeighbor(x, y, z + 1, visited, queue);
            checkNeighbor(x, y, z - 1, visited, queue);
        }

        long[] frag = new long[64];
        int fragCount = 0;
        for (int idx = 0; idx < 4096; idx++) {
            int x = idx & 15;
            int z = (idx >> 4) & 15;
            int y = (idx >> 8) & 15;
            if (getBit(x, y, z) && !visited[idx]) {
                frag[idx >>> 6] |= (1L << (idx & 63));
                setBit(x, y, z, false);
                fragCount++;
            }
        }

        if (fragCount > 0) {
            detached.add(frag);
            invalidateCache();
        }
        return detached;
    }

    private void checkNeighbor(int x, int y, int z, boolean[] visited, ArrayDeque<Integer> q) {
        if (x < 0 || x >= 16 || y < 0 || y >= 16 || z < 0 || z >= 16) return;
        int idx = (y << 8) | (z << 4) | x;
        if (!visited[idx] && getBit(x, y, z)) {
            visited[idx] = true;
            q.add(idx);
        }
    }

    private boolean isSupportNeighbor(BlockPos p) {
        if (level == null) return false;
        BlockState s = level.getBlockState(p);
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        if (s.getBlock() instanceof CarvedBlock) {
            return level.getBlockEntity(p) instanceof CarvedBlockEntity cbe && !cbe.isEmpty();
        }
        return s.isSolid();
    }

    /** Builds a fast 8x8x8 coalesced greedy VoxelShape so bullets & players pass cleanly through carved holes. */
    public VoxelShape getCachedShape() {
        if (cachedShape != null) return cachedShape;
        if (isEmpty()) {
            cachedShape = Shapes.empty();
            return cachedShape;
        }
        if (isFull()) {
            cachedShape = Shapes.block();
            return cachedShape;
        }

        boolean[][][] occ = new boolean[8][8][8];
        for (int gy = 0; gy < 8; gy++) {
            for (int gz = 0; gz < 8; gz++) {
                for (int gx = 0; gx < 8; gx++) {
                    boolean any = false;
                    outer:
                    for (int dy = 0; dy < 2; dy++) {
                        for (int dz = 0; dz < 2; dz++) {
                            for (int dx = 0; dx < 2; dx++) {
                                if (getBit(gx * 2 + dx, gy * 2 + dy, gz * 2 + dz)) {
                                    any = true;
                                    break outer;
                                }
                            }
                        }
                    }
                    occ[gy][gz][gx] = any;
                }
            }
        }

        VoxelShape result = Shapes.empty();
        boolean[][][] used = new boolean[8][8][8];
        for (int y = 0; y < 8; y++) {
            for (int z = 0; z < 8; z++) {
                for (int x = 0; x < 8; x++) {
                    if (!occ[y][z][x] || used[y][z][x]) continue;
                    int w = 1;
                    while (x + w < 8 && occ[y][z][x + w] && !used[y][z][x + w]) w++;
                    int d = 1;
                    outerD:
                    while (z + d < 8) {
                        for (int ix = x; ix < x + w; ix++) {
                            if (!occ[y][z + d][ix] || used[y][z + d][ix]) break outerD;
                        }
                        d++;
                    }
                    int h = 1;
                    outerH:
                    while (y + h < 8) {
                        for (int iz = z; iz < z + d; iz++) {
                            for (int ix = x; ix < x + w; ix++) {
                                if (!occ[y + h][iz][ix] || used[y + h][iz][ix]) break outerH;
                            }
                        }
                        h++;
                    }
                    for (int iy = y; iy < y + h; iy++)
                        for (int iz = z; iz < z + d; iz++)
                            for (int ix = x; ix < x + w; ix++)
                                used[iy][iz][ix] = true;

                    result = Shapes.or(result, Shapes.box(
                            x / 8.0, y / 8.0, z / 8.0,
                            (x + w) / 8.0, (y + h) / 8.0, (z + d) / 8.0));
                }
            }
        }
        cachedShape = result;
        return cachedShape;
    }

    /** Greedy-meshes exposed faces at full 16x16x16 micro-voxel precision for rendering. */
    public List<RenderQuad> getCachedQuads() {
        if (!renderDirty && cachedQuads != null) return cachedQuads;
        cachedQuads = buildGreedyQuads(voxels);
        renderDirty = false;
        return cachedQuads;
    }

    public static List<RenderQuad> buildGreedyQuads(long[] mask) {
        List<RenderQuad> quads = new ArrayList<>();
        for (Direction dir : Direction.values()) {
            int nx = dir.getStepX(), ny = dir.getStepY(), nz = dir.getStepZ();
            for (int slice = 0; slice < 16; slice++) {
                // Build 16x16 exposure mask for this slice (0 = empty, 1 = exterior, 2 = interior cut)
                int[][] grid = new int[16][16];
                for (int v = 0; v < 16; v++) {
                    for (int u = 0; u < 16; u++) {
                        int x = coordX(dir, slice, u, v);
                        int y = coordY(dir, slice, u, v);
                        int z = coordZ(dir, slice, u, v);
                        if (!bit(mask, x, y, z)) continue;
                        int ax = x + nx, ay = y + ny, az = z + nz;
                        boolean outside = ax < 0 || ax >= 16 || ay < 0 || ay >= 16 || az < 0 || az >= 16;
                        if (outside) {
                            grid[v][u] = 1;
                        } else if (!bit(mask, ax, ay, az)) {
                            grid[v][u] = 2;
                        }
                    }
                }
                // Greedy merge 16x16
                boolean[][] used = new boolean[16][16];
                for (int v = 0; v < 16; v++) {
                    for (int u = 0; u < 16; u++) {
                        int type = grid[v][u];
                        if (type == 0 || used[v][u]) continue;
                        int w = 1;
                        while (u + w < 16 && grid[v][u + w] == type && !used[v][u + w]) w++;
                        int h = 1;
                        outerH:
                        while (v + h < 16) {
                            for (int iu = u; iu < u + w; iu++) {
                                if (grid[v + h][iu] != type || used[v + h][iu]) break outerH;
                            }
                            h++;
                        }
                        for (int iv = v; iv < v + h; iv++)
                            for (int iu = u; iu < u + w; iu++)
                                used[iv][iu] = true;

                        quads.add(makeQuad(dir, slice, u, v, u + w, v + h, type == 2));
                    }
                }
            }
        }
        return quads;
    }

    private static boolean bit(long[] mask, int x, int y, int z) {
        int idx = (y << 8) | (z << 4) | x;
        return (mask[idx >>> 6] & (1L << (idx & 63))) != 0L;
    }

    private static int coordX(Direction dir, int s, int u, int v) {
        return switch (dir) {
            case WEST, EAST -> s;
            case NORTH, SOUTH, UP, DOWN -> u;
        };
    }

    private static int coordY(Direction dir, int s, int u, int v) {
        return switch (dir) {
            case DOWN, UP -> s;
            case NORTH, SOUTH, WEST, EAST -> v;
        };
    }

    private static int coordZ(Direction dir, int s, int u, int v) {
        return switch (dir) {
            case NORTH, SOUTH -> s;
            case DOWN, UP -> v;
            case WEST, EAST -> u;
        };
    }

    private static RenderQuad makeQuad(Direction dir, int slice, int u0, int v0, int u1, int v1, boolean interior) {
        float fu0 = u0 / 16.0F, fv0 = v0 / 16.0F, fu1 = u1 / 16.0F, fv1 = v1 / 16.0F;
        float d = (dir.getAxisDirection() == Direction.AxisDirection.POSITIVE ? (slice + 1) : slice) / 16.0F;
        return switch (dir) {
            case DOWN, UP -> new RenderQuad(dir, fu0, d, fv0, fu1, d, fv1, interior);
            case NORTH, SOUTH -> new RenderQuad(dir, fu0, fv0, d, fu1, fv1, d, interior);
            case WEST, EAST -> new RenderQuad(dir, d, fv0, fu0, d, fv1, fu1, interior);
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("OrigState", NbtUtils.writeBlockState(originalState));
        tag.putLongArray("Voxels", voxels);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("OrigState")) {
            originalState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("OrigState"));
        }
        if (tag.contains("Voxels")) {
            long[] arr = tag.getLongArray("Voxels");
            System.arraycopy(arr, 0, voxels, 0, Math.min(arr.length, 64));
        }
        invalidateCache();
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
