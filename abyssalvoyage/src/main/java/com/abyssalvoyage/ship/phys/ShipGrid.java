package com.abyssalvoyage.ship.phys;

import java.util.ArrayList;
import java.util.List;

/**
 * Voxel description of a ship used by the physics: mass, displacement and watertightness per cell.
 * Cell (x,y,z) occupies local box [x,x+1) x [y,y+1) x [z,z+1). Pure Java, no Minecraft types.
 */
public final class ShipGrid {
    public final int sx, sy, sz;
    public final float[] mass;
    public final float[] disp;
    public final boolean[] occ;
    public final boolean[] barrier;
    public final boolean[] support;

    public int count;
    /** Extra buoyancy of the bottom deck of light, flat rafts, so the deck stays above water. */
    private double deckLift = 1.0;
    public double totalMass;
    public double cx, cy, cz;
    public final double[] inertia = new double[9];
    public final double[] invInertia = new double[9];
    public int[][] colCells;
    public int[] bottomCells;
    public int[] hullCells;
    /** Local axis the bow points to: 0=+x 1=-x 2=+z 3=-z. */
    public int forwardAxis = 2;
    public int helm = -1;
    public double maxHorizontalSize;

    public ShipGrid(int sx, int sy, int sz) {
        this.sx = sx; this.sy = sy; this.sz = sz;
        int n = sx * sy * sz;
        mass = new float[n];
        disp = new float[n];
        occ = new boolean[n];
        barrier = new boolean[n];
        support = new boolean[n];
    }

    public int size() { return sx * sy * sz; }

    public int idx(int x, int y, int z) { return x + sx * (z + sz * y); }

    public void set(int x, int y, int z, float m, float d, boolean isBarrier) {
        int i = idx(x, y, z);
        occ[i] = true;
        mass[i] = m;
        disp[i] = d;
        barrier[i] = isBarrier;
    }

    public void clear(int i) {
        occ[i] = false; mass[i] = 0; disp[i] = 0; barrier[i] = false;
    }

    /** Recompute all derived data. Call after the last set()/clear(). */
    public void finish() {
        count = 0;
        totalMass = 0;
        double mx = 0, my = 0, mz = 0;
        double gx = 0, gy = 0, gz = 0;
        for (int y = 0; y < sy; y++)
            for (int z = 0; z < sz; z++)
                for (int x = 0; x < sx; x++) {
                    int i = idx(x, y, z);
                    if (!occ[i]) continue;
                    count++;
                    double m = mass[i];
                    totalMass += m;
                    mx += m * (x + 0.5); my += m * (y + 0.5); mz += m * (z + 0.5);
                    gx += x + 0.5; gy += y + 0.5; gz += z + 0.5;
                }
        if (count == 0) {
            cx = sx / 2.0; cy = sy / 2.0; cz = sz / 2.0;
            totalMass = 1;
        } else if (totalMass > 1e-6) {
            cx = mx / totalMass; cy = my / totalMass; cz = mz / totalMass;
        } else {
            cx = gx / count; cy = gy / count; cz = gz / count;
            totalMass = 1e-3;
        }
        java.util.Arrays.fill(inertia, 0);
        for (int y = 0; y < sy; y++)
            for (int z = 0; z < sz; z++)
                for (int x = 0; x < sx; x++) {
                    int i = idx(x, y, z);
                    if (!occ[i]) continue;
                    double m = Math.max(mass[i], 1e-4);
                    double dx = x + 0.5 - cx, dy = y + 0.5 - cy, dz = z + 0.5 - cz;
                    inertia[0] += m * (dy * dy + dz * dz) + m / 6.0;
                    inertia[4] += m * (dx * dx + dz * dz) + m / 6.0;
                    inertia[8] += m * (dx * dx + dy * dy) + m / 6.0;
                    inertia[1] -= m * dx * dy;
                    inertia[2] -= m * dx * dz;
                    inertia[5] -= m * dy * dz;
                }
        inertia[3] = inertia[1]; inertia[6] = inertia[2]; inertia[7] = inertia[5];
        Mat3.invert(inertia, invInertia);

        // support: air cell with an occupied cell somewhere below in its column
        java.util.Arrays.fill(support, false);
        colCells = new int[sx * sz][];
        List<Integer> bottom = new ArrayList<>();
        List<Integer> hull = new ArrayList<>();
        for (int z = 0; z < sz; z++)
            for (int x = 0; x < sx; x++) {
                boolean seen = false;
                int[] tmp = new int[sy];
                int n = 0;
                for (int y = 0; y < sy; y++) {
                    int i = idx(x, y, z);
                    if (occ[i]) {
                        seen = true;
                        if (disp[i] > 0 || !barrier[i]) tmp[n++] = i;
                        boolean below = y > 0 && occ[idx(x, y - 1, z)];
                        if (!below) bottom.add(i);
                        if (exposed(x, y, z)) hull.add(i);
                    } else if (seen) {
                        support[i] = true;
                        tmp[n++] = i;
                    }
                }
                colCells[x + sx * z] = java.util.Arrays.copyOf(tmp, n);
            }
        bottomCells = bottom.stream().mapToInt(Integer::intValue).toArray();
        hullCells = hull.stream().mapToInt(Integer::intValue).toArray();
        maxHorizontalSize = Math.max(sx, sz);
        deckLift = 1.0;
        double deck = 0;
        int deckCells = 0;
        for (int i = 0; i < sx * sz; i++) if (occ[i] && barrier[i]) { deck += disp[i]; deckCells++; }
        // only flat rafts made of light blocks: stone still sinks, deep hulls are unchanged
        // open decks only (water can get onto them): sealed hulls and stone behave as before
        boolean[] wet = new boolean[size()];
        double[] depth = new double[size()];
        for (int i = 0; i < size(); i++) depth[i] = 1.6 - (i / (sx * sz) + 0.5);
        flood(wet, depth, new int[size()]);
        boolean open = sy == 1;
        for (int i = sx * sz; i < Math.min(size(), 2 * sx * sz); i++) if (support[i] && wet[i]) open = true;
        if (open && deckCells * 2 >= sx * sz && totalMass <= count && deck > 0) {
            double w = estimateWaterline();
            if (Double.isNaN(w) || w > 0.4) deckLift = Math.max(1.0, totalMass / (0.4 * deck));
        }
    }

    private boolean exposed(int x, int y, int z) {
        return !isOcc(x + 1, y, z) || !isOcc(x - 1, y, z) || !isOcc(x, y + 1, z)
                || !isOcc(x, y - 1, z) || !isOcc(x, y, z + 1) || !isOcc(x, y, z - 1);
    }

    public boolean isOcc(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz && occ[idx(x, y, z)];
    }

    /** Effective displaced volume fraction of a cell given its flooding state. */
    public double eff(int i, boolean flooded) {
        if (i < sx * sz && occ[i] && barrier[i]) return disp[i] * deckLift;
        if (occ[i]) return (barrier[i] || flooded) ? disp[i] : 1.0;
        return flooded ? 0.0 : (support[i] ? 1.0 : 0.0);
    }

    /**
     * Floods cells reachable from outside the bounding box through non-barrier cells whose centers
     * are below the water surface. levelAt(i) returns (surfaceY - cellCenterY) in the caller's units.
     * waterDepth[i] > 0 means the cell center is under water.
     */
    public void flood(boolean[] flooded, double[] waterDepth, int[] queue) {
        java.util.Arrays.fill(flooded, false);
        int head = 0, tail = 0;
        for (int y = 0; y < sy; y++)
            for (int z = 0; z < sz; z++)
                for (int x = 0; x < sx; x++) {
                    boolean boundary = x == 0 || y == 0 || z == 0 || x == sx - 1 || y == sy - 1 || z == sz - 1;
                    if (!boundary) continue;
                    int i = idx(x, y, z);
                    if (barrier[i] || waterDepth[i] <= 0) continue;
                    flooded[i] = true;
                    queue[tail++] = i;
                }
        int layer = sx * sz;
        while (head < tail) {
            int i = queue[head++];
            int y = i / layer;
            int rem = i - y * layer;
            int z = rem / sx;
            int x = rem - z * sx;
            if (x > 0) tail = tryFlood(i - 1, flooded, waterDepth, queue, tail);
            if (x < sx - 1) tail = tryFlood(i + 1, flooded, waterDepth, queue, tail);
            if (z > 0) tail = tryFlood(i - sx, flooded, waterDepth, queue, tail);
            if (z < sz - 1) tail = tryFlood(i + sx, flooded, waterDepth, queue, tail);
            if (y > 0) tail = tryFlood(i - layer, flooded, waterDepth, queue, tail);
            if (y < sy - 1) tail = tryFlood(i + layer, flooded, waterDepth, queue, tail);
        }
    }

    private int tryFlood(int j, boolean[] flooded, double[] depth, int[] queue, int tail) {
        if (flooded[j] || barrier[j] || depth[j] <= 0) return tail;
        flooded[j] = true;
        queue[tail++] = j;
        return tail;
    }

    /**
     * Static equilibrium: height of the calm waterline above the keel (local y = 0) at which the
     * hull displaces its own mass, or NaN if it can never float.
     */
    public double estimateWaterline() {
        int n = size();
        boolean[] fl = new boolean[n];
        double[] depth = new double[n];
        int[] queue = new int[n];
        double prevW = 0, prevD = 0;
        double step = 0.125;
        int layer = sx * sz;
        for (double w = step; w <= sy + 1.0 + 1e-9; w += step) {
            for (int i = 0; i < n; i++) {
                int y = i / layer;
                depth[i] = w - (y + 0.5);
            }
            flood(fl, depth, queue);
            double d = 0;
            for (int i = 0; i < n; i++) {
                int y = i / layer;
                double f = Math.min(1.0, Math.max(0.0, w - y));
                if (f <= 0) continue;
                d += eff(i, fl[i]) * f;
            }
            if (d >= totalMass) {
                if (d - prevD < 1e-9) return w;
                return prevW + (w - prevW) * (totalMass - prevD) / (d - prevD);
            }
            prevW = w; prevD = d;
        }
        return Double.NaN;
    }
}
