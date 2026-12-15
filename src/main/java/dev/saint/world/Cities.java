package dev.saint.world;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

import static dev.saint.world.Prim.*;

/** The five kingdoms. Every method draws the part that falls inside the canvas chunk. */
final class Cities {
    private Cities() {
    }

    interface Placer {
        void place(Canvas c, int x, int z, int w, int d, Direction front, Random r, int i, int j);
    }

    static Random rng(int x, int z, int s) {
        return new Random((x * 73856093L) ^ (z * 19349663L) ^ (s * 83492791L));
    }

    /** a street grid with lots; streets use `street`, lots are handed to the placer. */
    static void grid(Canvas c, int cx, int cz, int g, int rMin, int rMax, int cell, BlockState street, Placer p, int seed) {
        for (int x = Math.max(c.x0, cx - rMax); x <= Math.min(c.x1, cx + rMax); x++)
            for (int z = Math.max(c.z0, cz - rMax); z <= Math.min(c.z1, cz + rMax); z++) {
                double d = Sites.dist(x, z, cx, cz);
                if (d < rMin - 2 || d > rMax + 6) continue;
                if (Math.floorMod(x - cx + 1, cell) < 3 || Math.floorMod(z - cz + 1, cell) < 3) c.solid(x, g, z, street);
            }
        int n = rMax / cell + 1;
        for (int i = -n; i <= n; i++)
            for (int j = -n; j <= n; j++) {
                int ox = cx + i * cell + 2, oz = cz + j * cell + 2, size = cell - 4;
                double mx = ox + size / 2.0, mz = oz + size / 2.0;
                double d = Sites.dist(mx, mz, cx, cz);
                if (d < rMin || d > rMax || !c.near(mx, mz, cell)) continue;
                Random r = rng(ox, oz, seed);
                Direction front = Math.abs(mx - cx) > Math.abs(mz - cz) ? (mx > cx ? Direction.WEST : Direction.EAST) : (mz > cz ? Direction.NORTH : Direction.SOUTH);
                p.place(c, ox, oz, size, size, front, r, i, j);
                if (i % 2 == 0 && j % 2 == 0) lampPost(c, ox - 2, oz - 2, g, sSaint(0));
            }
    }

    static void fountain(Canvas c, int cx, int cz, int g, double rad) {
        if (!c.near(cx, cz, rad + 2)) return;
        c.cyl(cx, cz, rad, g - 1, g - 1, S("marble"));
        c.cyl(cx, cz, rad, g, g, Blocks.WATER.defaultBlockState());
        c.ring(cx, cz, rad + 1, g, g + 1, S("marble_brick"));
        for (int y = g + 1; y <= g + 4; y++) c.set(cx, y, cz, S("marble_pillar"));
        c.set(cx, g + 5, cz, S("paper_lantern"));
    }

    static void stall(Canvas c, int x, int z, int g, Style s) {
        if (!c.near(x + 2, z + 2, 5)) return;
        for (int[] o : new int[][]{{0, 0}, {4, 0}, {0, 4}, {4, 4}})
            for (int y = 1; y <= 3; y++) c.set(x + o[0], g + y, z + o[1], Blocks.OAK_FENCE.defaultBlockState());
        c.box(x - 1, g + 4, z - 1, x + 5, g + 4, z + 5, s.slab.defaultBlockState());
        c.box(x + 1, g + 1, z + 1, x + 3, g + 1, z + 3, Blocks.BARREL.defaultBlockState());
    }

    // ================= SAINT CAPITAL =================
    static void capital(Canvas c) {
        int g = Sites.Region.SAINT.y;
        if (!c.near(0, 0, 135)) return;
        castle(c, g);
        fountain(c, 0, 48, g, 6);
        for (int k = 0; k < 6; k++) stall(c, -34 + k * 12, 60 + (k % 2) * 3, g, sSaint(k));
        grid(c, 0, 0, g, 70, 108, 16, S("marble_brick"), (cv, x, z, w, d, front, r, i, j) -> {
            int roll = r.nextInt(10);
            if (roll == 0) {
                cherry(cv, x + 6, z + 6, g, r);
                fountain(cv, x + 6, z + 6, g, 3);
            } else if (roll == 1) {
                cherry(cv, x + 3, z + 4, g, r);
                cherry(cv, x + 9, z + 8, g, r);
            } else {
                int hw = 7 + r.nextInt(4), hd = 7 + r.nextInt(4), h = r.nextInt(3) == 0 ? 8 : 5;
                house(cv, x + 1 + r.nextInt(2), z + 1 + r.nextInt(2), g, hw, hd, h, front, sSaint(i * 3 + j + 9), r);
            }
        }, 1);
        ringWall(c, 0, 0, 118, g, 9, sCastle(), 3);
        for (int a = 0; a < 360; a += 40) {
            int tx = (int) Math.round(118 * Math.cos(Math.toRadians(a + 20))), tz = (int) Math.round(118 * Math.sin(Math.toRadians(a + 20)));
            tower(c, tx, tz, g, 5, 16, sCastle(), true);
        }
        // gatehouse towers at the four roads
        for (int[] o : new int[][]{{118, 0}, {-118, 0}, {0, 118}, {0, -118}}) {
            tower(c, o[0] + (o[0] == 0 ? 6 : 0), o[1] + (o[1] == 0 ? 6 : 0), g, 4, 20, sCastle(), true);
            tower(c, o[0] - (o[0] == 0 ? 6 : 0), o[1] - (o[1] == 0 ? 6 : 0), g, 4, 20, sCastle(), true);
        }
    }

    static void castle(Canvas c, int g) {
        Style s = sCastle();
        if (!c.near(0, 0, 64)) return;
        for (int k = 0; k < 3; k++) c.cyl(0, 0, 58 - k * 2, g + 1 + k, g + 1 + k, S(k == 2 ? "marble_brick" : "marble"));
        c.ring(0, 0, 56, g + 4, g + 5, S("marble_brick"));
        int f = g + 3, top = g + 30;
        // keep
        c.air(-21, f + 1, -19, 21, top, 19);
        c.shell(-22, f + 1, -20, 22, top, 20, s.wall);
        for (int y = f + 1; y <= top; y += 8) {
            c.box(-22, y, -20, 22, y, -20, s.trim);
            c.box(-22, y, 20, 22, y, 20, s.trim);
            c.box(-22, y, -20, -22, y, 20, s.trim);
            c.box(22, y, -20, 22, y, 20, s.trim);
        }
        for (int x = -18; x <= 18; x += 6) {
            c.box(x, f + 8, -20, x, f + 13, -20, Blocks.GLASS_PANE.defaultBlockState());
            c.box(x, f + 8, 20, x, f + 13, 20, Blocks.GLASS_PANE.defaultBlockState());
            c.box(x, f + 17, -20, x, f + 21, -20, Blocks.GLASS_PANE.defaultBlockState());
            c.box(x, f + 17, 20, x, f + 21, 20, Blocks.GLASS_PANE.defaultBlockState());
        }
        for (int z = -14; z <= 14; z += 7) {
            c.box(-22, f + 8, z, -22, f + 13, z, Blocks.GLASS_PANE.defaultBlockState());
            c.box(22, f + 8, z, 22, f + 13, z, Blocks.GLASS_PANE.defaultBlockState());
        }
        c.box(-21, top, -19, 21, top, 19, s.floor);
        // entrance
        c.air(-5, f + 1, 20, 5, f + 12, 20);
        c.box(-6, f + 1, 21, -6, f + 12, 21, s.pillar);
        c.box(6, f + 1, 21, 6, f + 12, 21, s.pillar);
        c.box(-6, f + 13, 20, 6, f + 14, 21, s.trim);
        // hall: pillars, carpet, chandeliers
        for (int z = -14; z <= 14; z += 7)
            for (int x : new int[]{-11, 11}) {
                c.box(x, f + 1, z, x, top - 1, z, s.pillar);
                c.set(x, f + 10, z + 1, s.lamp);
            }
        for (int z = -16; z <= 19; z++) c.box(-1, f + 1, z, 1, f + 1, z, Blocks.RED_CARPET.defaultBlockState());
        for (int z = -12; z <= 12; z += 12) {
            for (int y = top - 1; y >= top - 4; y--) c.set(0, y, z, Blocks.CHAIN.defaultBlockState());
            c.set(0, top - 5, z, s.lamp);
        }
        // throne
        c.box(-7, f + 1, -19, 7, f + 1, -12, S("marble"));
        c.box(-5, f + 2, -19, 5, f + 2, -15, S("marble_brick"));
        c.set(0, f + 3, -18, Canvas.stair(B("marble_stairs"), Direction.SOUTH, false));
        c.set(-1, f + 3, -18, Canvas.slab(B("marble_slab"), false));
        c.set(1, f + 3, -18, Canvas.slab(B("marble_slab"), false));
        c.box(-1, f + 4, -19, 1, f + 8, -19, S("marble_brick"));
        c.box(0, f + 9, -19, 0, f + 9, -19, S("gold_trim"));
        c.box(-2, f + 4, -19, -2, f + 6, -19, S("gold_trim"));
        c.box(2, f + 4, -19, 2, f + 6, -19, S("gold_trim"));
        // roof of the keep first, then the tall tower rising through it
        hipRoof(c, -24, -22, 24, 22, top + 1, s, 6);
        c.air(-8, top + 1, -8, 8, top + 22, 8);
        c.shell(-9, top + 1, -9, 9, top + 22, 9, s.wall);
        for (int y = top + 5; y <= top + 17; y += 6)
            for (int k = -6; k <= 6; k += 6) {
                c.set(k, y, -9, Blocks.GLASS_PANE.defaultBlockState());
                c.set(k, y, 9, Blocks.GLASS_PANE.defaultBlockState());
                c.set(-9, y, k, Blocks.GLASS_PANE.defaultBlockState());
                c.set(9, y, k, Blocks.GLASS_PANE.defaultBlockState());
            }
        c.box(-9, top + 22, -9, 9, top + 22, 9, s.trim);
        hipRoof(c, -11, -11, 11, 11, top + 23, s);
        for (int k = 0; k < 6; k++) c.set(0, top + 35 + k, 0, S("gold_trim"));
        // corner towers
        for (int sx : new int[]{-1, 1})
            for (int sz : new int[]{-1, 1}) tower(c, sx * 27, sz * 25, g + 3, 6, 40, s, true);
    }

    // ================= SALTY DOCKS =================
    static void docks(Canvas c) {
        int g = Sites.Region.DOCKS.y, cz0 = Sites.D, water = Sites.SEA;
        // bridge from the mainland
        if (c.near(0, cz0 - 200, 130)) {
            for (int z = Math.max(c.z0, cz0 - 322); z <= Math.min(c.z1, cz0 - 90); z++)
                for (int x = Math.max(c.x0, -3); x <= Math.min(c.x1, 3); x++) {
                    int deck = 66;
                    if (Math.abs(x) <= 2) c.solid(x, deck, z, S("weathered_wood"));
                    if (Math.abs(x) == 2) c.set(x, deck + 1, z, Blocks.OAK_FENCE.defaultBlockState());
                    if (Math.abs(x) <= 2) c.air(x, deck + 1 + (Math.abs(x) == 2 ? 1 : 0), z, x, deck + 4, z);
                    if (z % 12 == 0 && Math.abs(x) == 2) groundFill(c, x, z, deck - 1, S("timber"));
                    if (z % 24 == 0 && Math.abs(x) == 2) {
                        c.set(x, deck + 2, z, Blocks.OAK_FENCE.defaultBlockState());
                        c.set(x, deck + 3, z, S("paper_lantern"));
                    }
                }
        }
        if (!c.near(0, cz0, 140)) return;
        grid(c, 0, cz0, g, 22, 84, 14, S("weathered_wood"), (cv, x, z, w, d, front, r, i, j) -> {
            int roll = r.nextInt(8);
            if (roll == 0) stall(cv, x + 2, z + 2, g, sDocks(i));
            else house(cv, x + 1, z + 1, g, 8 + r.nextInt(3), 8 + r.nextInt(3), 5 + (r.nextInt(3) == 0 ? 3 : 0), front, sDocks(i + j), r);
        }, 2);
        // canals (east-west lines) cut through the island, quay walls either side
        for (int x = Math.max(c.x0, -110); x <= Math.min(c.x1, 110); x++)
            for (int z = Math.max(c.z0, cz0 - 90); z <= Math.min(c.z1, cz0 + 110); z++) {
                if (Math.abs(x) <= 2) continue;
                int rz = z - cz0;
                if (Math.floorMod(rz + 1, 14) < 3 && Math.abs(rz) > 18 && Sites.dist(x, z, 0, cz0) < 104) {
                    c.solid(x, water - 5, z, S("coral_stone"));
                    for (int y = water - 4; y <= water; y++) c.solid(x, y, z, Blocks.WATER.defaultBlockState());
                    c.air(x, water + 1, z, x, g + 3, z);
                }
            }
        // harbor hall
        house(c, -15, cz0 - 11, g, 31, 23, 10, Direction.SOUTH, sDocks(0), rng(1, 2, 3));
        tower(c, 52, cz0 - 52, g, 5, 38, sDocks(0), true);
        for (int y = g + 36; y <= g + 38; y++) c.ring(52, cz0 - 52, 3, y, y, S("rune_glow"));
        c.set(52, g + 36, cz0 - 52, S("paper_lantern"));
        // piers and ships
        for (int px : new int[]{-30, 0, 30})
            for (int z = Math.max(c.z0, cz0 + 78); z <= Math.min(c.z1, cz0 + 140); z++)
                for (int x = Math.max(c.x0, px - 2); x <= Math.min(c.x1, px + 2); x++) {
                    c.solid(x, water + 2, z, S("weathered_wood"));
                    if (Math.abs(x - px) == 2 && z % 8 == 0) groundFill(c, x, z, water + 1, S("timber"));
                    if (Math.abs(x - px) == 2 && z % 8 == 4) c.set(x, water + 3, z, S("paper_lantern"));
                }
        ship(c, -48, cz0 + 120, water, false);
        ship(c, 48, cz0 + 125, water, false);
        for (int[] gs : new int[][]{{-130, 215}, {140, 195}, {10, 255}}) {
            c.decay = 0.18;
            ship(c, gs[0], cz0 + gs[1], water, true);
            c.decay = 0;
        }
        // statue of the sea
        c.cyl(0, cz0 + 40, 4, g + 1, g + 1, S("marble"));
        for (int y = g + 2; y <= g + 9; y++) c.set(0, y, cz0 + 40, S("coral_stone"));
        c.set(0, g + 10, cz0 + 40, S("rune_glow"));
        fountain(c, 0, cz0 - 28, g, 4);
        // the way down to the ancient city: a wide shaft with a ladder
        shaft(c, 0, cz0 + 62, g);
    }

    static void shaft(Canvas c, int x, int z, int g) {
        if (!c.near(x, z, 8)) return;
        c.cyl(x, z, 5, g, g, S("ancient_stone"));
        c.ring(x, z, 5, g + 1, g + 2, S("ancient_stone"));
        c.air(x - 2, Sites.CITY_FLOOR, z - 2, x + 2, g + 1, z + 2);
        c.box(x - 3, Sites.CITY_FLOOR, z - 3, x + 3, g, z - 3, S("ancient_stone"));
        c.box(x - 3, Sites.CITY_FLOOR, z + 3, x + 3, g, z + 3, S("ancient_stone"));
        c.box(x - 3, Sites.CITY_FLOOR, z - 3, x - 3, g, z + 3, S("ancient_stone"));
        c.box(x + 3, Sites.CITY_FLOOR, z - 3, x + 3, g, z + 3, S("ancient_stone"));
        for (int y = Sites.CITY_FLOOR; y <= g; y++) c.set(x, y, z - 2, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH));
        c.set(x, g + 1, z + 3, S("paper_lantern"));
        for (int y = Sites.CITY_FLOOR; y < g; y += 9) c.set(x + 2, y + 2, z + 2, S("rune_glow"));
        // glowing sign
        c.ring(x, z, 4, g + 1, g + 1, S("rune_glow"));
    }

    // ================= DIDAN PEAKS =================
    static void peaks(Canvas c) {
        Sites.Region reg = Sites.Region.PEAKS;
        int g = reg.y, cx = reg.cx, cz = reg.cz;
        if (c.near(Sites.PEAK_CENTRE[0], Sites.PEAK_CENTRE[1], 40)) roost(c);
        if (!c.near(cx, cz, 100)) return;
        Style s = sPeaks();
        // forge hall
        house(c, cx - 14, cz - 10, g, 29, 21, 11, Direction.WEST, s, rng(3, 3, 3));
        for (int k = -1; k <= 1; k += 2) {
            for (int y = g + 11; y <= g + 22; y++) c.box(cx + k * 8, y, cz - 4, cx + k * 8 + 1, y, cz - 3, S("obsidian_tile"));
            c.set(cx + k * 8, g + 23, cz - 4, Blocks.CAMPFIRE.defaultBlockState());
        }
        c.box(cx - 4, g, cz - 2, cx + 4, g, cz + 2, S("ember_stone"));
        c.box(cx - 3, g, cz - 1, cx + 3, g, cz + 1, Blocks.LAVA.defaultBlockState());
        c.set(cx - 6, g + 1, cz, Blocks.ANVIL.defaultBlockState());
        c.set(cx + 6, g + 1, cz, Blocks.ANVIL.defaultBlockState());
        c.set(cx, g + 1, cz - 5, Blocks.BLAST_FURNACE.defaultBlockState());
        c.set(cx, g + 1, cz + 5, Blocks.SMITHING_TABLE.defaultBlockState());
        grid(c, cx, cz, g, 30, 66, 14, S("obsidian_tile"), (cv, x, z, w, d, front, r, i, j) -> {
            if (r.nextInt(4) == 0) stall(cv, x + 2, z + 2, g, s);
            else house(cv, x + 1, z + 1, g, 8 + r.nextInt(3), 8 + r.nextInt(3), 6 + r.nextInt(3), front, s, r);
        }, 4);
        ringWall(c, cx, cz, 80, g, 6, s, 3);
        // landing platforms for the dragonkin
        for (int a : new int[]{-50, 0, 50}) {
            int px = cx + (int) Math.round(66 * Math.cos(Math.toRadians(a))) , pz = cz + (int) Math.round(66 * Math.sin(Math.toRadians(a)));
            if (a == 0) continue;
            padDisc(c, px, pz, 8, g, S("obsidian_tile"));
            c.ring(px, pz, 7, g, g, S("gold_trim"));
            c.ring(px, pz, 4, g, g, S("gold_trim"));
            for (int k = 0; k < 4; k++) {
                int bx = px + (int) Math.round(7 * Math.cos(k * Math.PI / 2 + 0.78)), bz = pz + (int) Math.round(7 * Math.sin(k * Math.PI / 2 + 0.78));
                for (int y = 1; y <= 5; y++) c.set(bx, g + y, bz, S("gold_trim"));
                c.set(bx, g + 6, bz, S("paper_lantern"));
            }
        }
        // dragon skull gate on the road side
        int gx = cx - 76;
        for (int sz : new int[]{-5, 5})
            for (int y = 1; y <= 14; y++) c.box(gx - 1, g + y, cz + sz - 1, gx + 1, g + y, cz + sz + 1, S(y > 11 ? "dragon_scale" : "ice_stone"));
        c.box(gx - 2, g + 15, cz - 8, gx + 2, g + 17, cz + 8, S("dragon_scale"));
        for (int sz : new int[]{-7, 7}) for (int y = 18; y <= 22; y++) c.set(gx, g + y, cz + sz + (y - 18) * (sz > 0 ? 1 : -1) / 2, S("gold_trim"));
        c.set(gx, g + 16, cz, S("rune_glow"));
        for (int k = 0; k < 6; k++) c.set(cx - 90 + k * 2, g + 1, cz - 3, S("ice_stone"));
    }

    static void padDisc(Canvas c, int cx, int cz, double r, int y, BlockState s) {
        pad(c, cx, cz, r, y, s);
    }

    /** where Glacierfang roosts, on the very top. */
    static void roost(Canvas c) {
        int cx = Sites.PEAK_CENTRE[0], cz = Sites.PEAK_CENTRE[1], y = 252;
        c.air(cx - 28, y + 1, cz - 28, cx + 28, y + 40, cz + 28);
        pad(c, cx, cz, 26, y, S("ice_stone"));
        c.ring(cx, cz, 25, y, y, S("rune_glow"));
        c.ring(cx, cz, 14, y, y, S("rune_glow"));
        for (int k = 0; k < 8; k++) {
            int px = cx + (int) Math.round(22 * Math.cos(k * Math.PI / 4)), pz = cz + (int) Math.round(22 * Math.sin(k * Math.PI / 4));
            for (int h = 1; h <= 9 + (k % 3) * 3; h++) c.cyl(px, pz, h > 9 ? 1.2 : 2, y + h, y + h, S("ice_stone"));
        }
        for (int k = 0; k < 3; k++) c.set(cx, y + 1 + k, cz, S("star_crystal"));
    }

    // ================= FAIRYTALE FOREST =================
    static void forest(Canvas c) {
        Sites.Region reg = Sites.Region.FOREST;
        int g = reg.y, cx = reg.cx, cz = reg.cz;
        if (!c.near(cx, cz, 140)) return;
        Style s = sForest(0);
        giantTree(c, cx, cz, g, 60, 10, rng(cx, cz, 5), true, s);
        int[][] ring1 = new int[6][2];
        for (int k = 0; k < 6; k++) {
            ring1[k][0] = cx + (int) Math.round(58 * Math.cos(k * Math.PI / 3 + 0.3));
            ring1[k][1] = cz + (int) Math.round(58 * Math.sin(k * Math.PI / 3 + 0.3));
            giantTree(c, ring1[k][0], ring1[k][1], g, 60, 5, rng(k, 1, 6), true, s);
        }
        for (int k = 0; k < 6; k++) bridge(c, ring1[k][0], ring1[k][1], ring1[(k + 1) % 6][0], ring1[(k + 1) % 6][1], g + 20, s);
        for (int k = 0; k < 6; k++) bridge(c, cx, cz, ring1[k][0], ring1[k][1], g + 20, s);
        for (int k = 0; k < 9; k++) {
            int tx = cx + (int) Math.round(96 * Math.cos(k * Math.PI * 2 / 9 + 0.1)), tz = cz + (int) Math.round(96 * Math.sin(k * Math.PI * 2 / 9 + 0.1));
            giantTree(c, tx, tz, g, 45, 4, rng(k, 2, 6), true, s);
        }
        grid(c, cx, cz, g, 28, 88, 18, S("weathered_wood"), (cv, x, z, w, d, front, r, i, j) -> {
            if (r.nextInt(3) == 0) house(cv, x + 2, z + 2, g, 8, 8, 5, front, sForest(i), r);
            else if (r.nextInt(3) == 0) stall(cv, x + 4, z + 4, g, s);
        }, 6);
        // the library's heart: glowing book pillars at the foot of the world tree
        for (int k = 0; k < 8; k++) {
            int bx = cx + (int) Math.round(16 * Math.cos(k * Math.PI / 4)), bz = cz + (int) Math.round(16 * Math.sin(k * Math.PI / 4));
            for (int y = 1; y <= 3; y++) c.set(bx, g + y, bz, Blocks.BOOKSHELF.defaultBlockState());
            c.set(bx, g + 4, bz, S("paper_lantern"));
        }
        // entrance to the hollow trunk
        c.air(cx + 8, g + 1, cz - 1, cx + 12, g + 3, cz + 1);
        c.air(cx - 8, g + 1, cz - 8, cx + 8, g + 18, cz + 8);
        c.cyl(cx, cz, 8, g, g, S("weathered_wood"));
        for (int a = 0; a < 360; a += 30) {
            int bx = cx + (int) Math.round(7 * Math.cos(Math.toRadians(a))), bz = cz + (int) Math.round(7 * Math.sin(Math.toRadians(a)));
            for (int y = 1; y <= 6; y++) c.set(bx, g + y, bz, Blocks.BOOKSHELF.defaultBlockState());
        }
        c.set(cx, g + 1, cz, S("waypoint_shrine"));
    }

    static void bridge(Canvas c, int x0, int z0, int x1, int z1, int y, Style s) {
        int n = (int) Sites.dist(x0, z0, x1, z1);
        if (!c.near((x0 + x1) / 2.0, (z0 + z1) / 2.0, n / 2.0 + 4)) return;
        for (int k = 0; k <= n; k++) {
            double t = k / (double) n;
            int x = (int) Math.round(x0 + (x1 - x0) * t), z = (int) Math.round(z0 + (z1 - z0) * t);
            c.solid(x, y, z, S("weathered_wood"));
            c.solid(x + 1, y, z, S("weathered_wood"));
            c.solid(x, y, z + 1, S("weathered_wood"));
            if (k % 6 == 0) c.set(x + 2, y + 1, z + 2, s.lamp);
        }
    }

    // ================= HELLSCAPES =================
    static void hell(Canvas c) {
        Sites.Region reg = Sites.Region.HELL;
        int g = reg.y, cx = reg.cx, cz = reg.cz;
        if (!c.near(cx, cz, 130)) return;
        Style s = sHell();
        pagoda(c, cx, cz, g, 5, s);
        // lava moat
        for (int x = Math.max(c.x0, cx - 90); x <= Math.min(c.x1, cx + 90); x++)
            for (int z = Math.max(c.z0, cz - 90); z <= Math.min(c.z1, cz + 90); z++) {
                double d = Sites.dist(x, z, cx, cz);
                if (d < 76 || d > 84) continue;
                if (Math.abs(x - cx) <= 3 || Math.abs(z - cz) <= 3) {
                    c.solid(x, g, z, S("obsidian_tile"));
                    if (Math.abs(Math.abs(x - cx) <= 3 ? x - cx : z - cz) == 3) c.set(x, g + 1, z, S("lacquer_pillar"));
                    continue;
                }
                c.solid(x, g - 6, z, S("obsidian_tile"));
                for (int y = g - 5; y <= g - 1; y++) c.solid(x, y, z, Blocks.LAVA.defaultBlockState());
                c.air(x, g, z, x, g + 3, z);
            }
        grid(c, cx, cz, g, 34, 70, 16, S("obsidian_tile"), (cv, x, z, w, d, front, r, i, j) -> {
            int roll = r.nextInt(9);
            if (roll == 0) logPile(cv, x + 3, z + 3, g);
            else if (roll == 1) stall(cv, x + 3, z + 3, g, s);
            else house(cv, x + 1, z + 1, g, 8 + r.nextInt(4), 8 + r.nextInt(4), 5 + r.nextInt(3), front, s, r);
        }, 7);
        for (int k : new int[]{-1, 1}) {
            torii(c, cx + k * 0, cz + k * 96, g, true);
            torii(c, cx + k * 96, cz, g, false);
        }
        for (int k = 0; k < 8; k++) {
            int lx = cx + (int) Math.round(90 * Math.cos(k * Math.PI / 4 + 0.39)), lz = cz + (int) Math.round(90 * Math.sin(k * Math.PI / 4 + 0.39));
            for (int y = 1; y <= 7; y++) c.set(lx, g + y, lz, S("obsidian_tile"));
            c.set(lx, g + 8, lz, Blocks.CAMPFIRE.defaultBlockState());
        }
    }

    static void logPile(Canvas c, int x, int z, int g) {
        if (!c.near(x + 2, z + 2, 5)) return;
        for (int l = 0; l < 3; l++)
            for (int k = 0; k < 4 - l; k++) c.set(x + k + l / 2, g + 1 + l, z, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.Z));
        for (int k = 0; k < 4; k++) c.set(x + 5, g + 1, z + k, Blocks.COAL_BLOCK.defaultBlockState());
    }

    static void torii(Canvas c, int x, int z, int g, boolean alongX) {
        if (!c.near(x, z, 12)) return;
        BlockState p = S("lacquer_pillar"), beam = S("lacquer");
        for (int k : new int[]{-6, 6})
            for (int y = 1; y <= 12; y++) c.set(alongX ? x + k : x, g + y, alongX ? z : z + k, p);
        for (int k = -8; k <= 8; k++) {
            c.set(alongX ? x + k : x, g + 12, alongX ? z : z + k, beam);
            c.set(alongX ? x + k : x, g + 13, alongX ? z : z + k, S("dark_roof"));
            if (Math.abs(k) <= 5) c.set(alongX ? x + k : x, g + 9, alongX ? z : z + k, beam);
        }
        c.set(alongX ? x - 9 : x, g + 14, alongX ? z : z - 9, S("dark_roof"));
        c.set(alongX ? x + 9 : x, g + 14, alongX ? z : z + 9, S("dark_roof"));
        c.set(x, g + 8, z, S("paper_lantern"));
    }

    /** a multi-tier pagoda. */
    static void pagoda(Canvas c, int cx, int cz, int g, int tiers, Style s) {
        if (!c.near(cx, cz, 30)) return;
        int y = g;
        c.cyl(cx, cz, 18, g, g + 1, S("obsidian_tile"));
        y = g + 2;
        for (int t = 0; t < tiers; t++) {
            int half = 11 - t * 2;
            int h = 6;
            c.air(cx - half, y + 1, cz - half, cx + half, y + h, cz + half);
            c.box(cx - half, y, cz - half, cx + half, y, cz + half, s.floor);
            c.shell(cx - half, y + 1, cz - half, cx + half, y + h, cz + half, s.wall);
            for (int k = -half; k <= half; k += half) {
                for (int yy = y + 1; yy <= y + h; yy++) {
                    c.set(cx + k, yy, cz - half, s.post);
                    c.set(cx + k, yy, cz + half, s.post);
                    c.set(cx - half, yy, cz + k, s.post);
                    c.set(cx + half, yy, cz + k, s.post);
                }
            }
            c.air(cx - 1, y + 1, cz + half, cx + 1, y + 3, cz + half);
            c.box(cx - half, y + 3, cz - half, cx - half, y + 4, cz - half, S("paper_lantern"));
            hipRoof(c, cx - half - 2, cz - half - 2, cx + half + 2, cz + half + 2, y + h + 1, s);
            y += h + 2;
        }
        for (int k = 0; k < 8; k++) c.set(cx, y + k - 1, cz, S("gold_trim"));
        c.set(cx, y + 7, cz, S("paper_lantern"));
    }

    /** the abandoned kingdom the oni fled from. */
    static void oldHell(Canvas c) {
        int cx = Sites.OLD_HELL[0], cz = Sites.OLD_HELL[1], g = 60;
        if (!c.near(cx, cz, 120)) return;
        Style s = sHell();
        c.decay = 0.3;
        c.salt = 11;
        pagoda(c, cx, cz, g, 4, s);
        grid(c, cx, cz, g, 40, 70, 16, S("obsidian_tile"), (cv, x, z, w, d, front, r, i, j) -> {
            if (r.nextInt(3) > 0) house(cv, x + 1, z + 1, g, 8 + r.nextInt(3), 8 + r.nextInt(3), 5, front, s, r);
        }, 8);
        ringWall(c, cx, cz, 82, g, 9, s, 3);
        c.decay = 0;
        // the great hall courtyard where the warlord waits
        pad(c, cx, cz + 34, 30, g, S("obsidian_tile"));
        c.ring(cx, cz + 34, 29, g, g, S("rune_glow"));
        c.ring(cx, cz + 34, 20, g, g, S("ember_stone"));
        for (int k = 0; k < 10; k++) {
            int px = cx + (int) Math.round(27 * Math.cos(k * Math.PI / 5)), pz = cz + 34 + (int) Math.round(27 * Math.sin(k * Math.PI / 5));
            int h = 5 + (k * 7) % 9;
            for (int y = 1; y <= h; y++) c.set(px, g + y, pz, S("lacquer_pillar"));
            c.set(px, g + h + 1, pz, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        for (int k = 0; k < 30; k++) {
            int bx = cx + (int) (Sites.rnd(k, 1, 77) * 60 - 30), bz = cz + 34 + (int) (Sites.rnd(k, 2, 78) * 60 - 30);
            if (Sites.dist(bx, bz, cx, cz + 34) < 30) c.set(bx, g + 1, bz, Blocks.COBWEB.defaultBlockState());
        }
    }
}
