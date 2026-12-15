package dev.saint.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

import static dev.saint.world.Prim.*;

/** The ancient places: the sunken city, the Kraken's domain, the observatory, the abyss, and the crater. */
final class Ruins {
    private Ruins() {
    }

    static void pedestals(Canvas c) {
        for (PuzzleSites.Def d : PuzzleSites.ALL.values())
            for (BlockPos p : d.pedestals()) {
                if (!c.inside(p.getX(), p.getZ())) continue;
                c.solid(p.getX(), p.getY() - 1, p.getZ(), S("ancient_stone"));
                c.solid(p.getX(), p.getY(), p.getZ(), S("rune_pedestal"));
                c.solid(p.getX(), p.getY() + 1, p.getZ(), Blocks.AIR.defaultBlockState());
            }
    }

    static void crater(Canvas c) {
        int cx = Sites.CRATER[0], cz = Sites.CRATER[1];
        if (!c.near(cx, cz, 30)) return;
        int y = Sites.height(cx, cz);
        c.disc(cx, cz, 9, y, S("obsidian_tile"));
        c.ring(cx, cz, 9, y, y, Blocks.MAGMA_BLOCK.defaultBlockState());
        c.solid(cx, y + 1, cz, S("star_altar"));
        for (int k = 0; k < 5; k++) {
            int px = cx + (int) Math.round(5 * Math.cos(k * 1.2566)), pz = cz + (int) Math.round(5 * Math.sin(k * 1.2566));
            for (int h = 1; h <= 3 + k % 3; h++) c.set(px, y + h, pz, S("star_crystal"));
        }
        for (int k = 0; k < 24; k++) {
            int px = cx + (int) Math.round(12 * Math.cos(k * 0.2618)), pz = cz + (int) Math.round(12 * Math.sin(k * 0.2618));
            int hh = Sites.height(px, pz);
            c.set(px, hh + 1, pz, k % 3 == 0 ? Blocks.FIRE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
    }

    static void ancientCity(Canvas c) {
        int cz = Sites.ANCIENT_CITY[1], f = Sites.CITY_FLOOR;
        if (!c.near(0, cz, 90) && !c.near(0, cz - 50, 20)) return;
        Style s = sRuin();
        // tunnel from the shaft
        c.air(-3, f + 1, Sites.D + 62, 3, f + 5, cz - 59);
        c.box(-4, f, Sites.D + 62, 4, f, cz - 59, S("ancient_stone"));
        for (int z = Sites.D + 70; z < cz - 60; z += 10) c.set(0, f + 5, z, S("rune_glow"));
        c.box(-66, f, cz - 62, 66, f, cz + 62, S("ancient_stone"));
        c.air(-64, f + 1, cz - 60, 64, 36, cz + 60);
        c.shell(-65, f, cz - 61, 65, 37, cz + 61, S("ancient_stone"));
        c.box(-65, 37, cz - 61, 65, 38, cz + 61, S("ancient_stone"));
        // columns
        for (int x = -60; x <= 60; x += 12)
            for (int z = cz - 54; z <= cz + 54; z += 12) {
                if (Math.abs(x) < 22 && Math.abs(z - cz) < 22) continue;
                c.decay = 0.06;
                c.box(x, f + 1, z, x, 36, z, S("marble_pillar"));
                c.decay = 0;
                c.set(x, f + 12, z + 1, S("rune_glow"));
            }
        // glowing floor circles
        for (int r : new int[]{12, 24, 34}) c.ring(0, cz, r, f, f, S("rune_glow"));
        // central ziggurat
        for (int k = 0; k < 5; k++) c.box(-11 + k * 2, f + 1 + k, cz - 11 + k * 2, 11 - k * 2, f + 1 + k, cz + 11 - k * 2, S(k % 2 == 0 ? "ancient_stone" : "marble_brick"));
        for (int h = 6; h <= 9; h++) c.set(0, f + h, cz, S("star_crystal"));
        for (int k = 0; k < 4; k++) {
            int px = (int) Math.round(10 * Math.cos(k * Math.PI / 2 + 0.78)), pz = (int) Math.round(10 * Math.sin(k * Math.PI / 2 + 0.78));
            for (int h = 1; h <= 6; h++) c.set(px, f + h, cz + pz, S("rune_stone"));
        }
        // puzzle rooms
        puzzleRoom(c, -50, cz, f, true);
        puzzleRoom(c, 50, cz, f, false);
        // archives: shelves along the back wall
        for (int x = -50; x <= 50; x++)
            if (Math.abs(x) > 8) for (int y = f + 1; y <= f + 6; y++) c.set(x, y, cz + 59, Blocks.BOOKSHELF.defaultBlockState());
        for (int x = -40; x <= 40; x += 10) c.set(x, f + 7, cz + 58, S("rune_glow"));
        c.set(0, f + 1, cz - 56, S("waypoint_shrine"));
    }

    static void puzzleRoom(Canvas c, int x, int cz, int f, boolean west) {
        if (!c.near(x, cz, 12)) return;
        c.air(x - 8, f + 1, cz - 9, x + 8, f + 7, cz + 9);
        c.shell(x - 9, f, cz - 10, x + 9, f + 8, cz + 10, S("marble_brick"));
        c.box(x - 9, f + 8, cz - 10, x + 9, f + 8, cz + 10, S("marble_brick"));
        c.box(x - 8, f, cz - 9, x + 8, f, cz + 9, S("rune_stone"));
        int doorX = west ? x + 9 : x - 9;
        c.air(doorX, f + 1, cz - 1, doorX, f + 3, cz + 1);
        c.box(doorX, f + 1, cz - 1, doorX, f + 4, cz + 1, S("rune_stone"));
        c.set(x, f + 6, cz, S("rune_glow"));
    }

    static void krakenDomain(Canvas c) {
        int cx = Sites.KRAKEN_DOMAIN[0], cz = Sites.KRAKEN_DOMAIN[1], f = Sites.DOMAIN_FLOOR;
        if (!c.near(cx, cz, 46)) return;
        for (int x = Math.max(c.x0, cx - 42); x <= Math.min(c.x1, cx + 42); x++)
            for (int z = Math.max(c.z0, cz - 42); z <= Math.min(c.z1, cz + 42); z++) {
                double d = Sites.dist(x, z, cx, cz);
                if (d > 41) continue;
                int top = f + (int) Math.round(27 * Math.sqrt(Math.max(0, 1 - d * d / (41.0 * 41.0))));
                c.solid(x, f, z, d < 30 ? S("coral_stone") : S("ancient_stone"));
                if (top > f) c.air(x, f + 1, z, x, top, z);
                if (d > 36 && top > f) for (int y = f + 1; y <= top; y++) if (y > top - 2 || d > 40) c.set(x, y, z, S("ancient_stone"));
            }
        c.ring(cx, cz, 20, f, f, S("rune_glow"));
        c.ring(cx, cz, 10, f, f, S("ember_stone"));
        // a ribcage of something very large
        for (int k = -4; k <= 4; k++) {
            int z = cz + k * 4;
            for (int a = 10; a <= 170; a += 5) {
                int x = cx + (int) Math.round(-30 + 0 + 12 * Math.cos(Math.toRadians(a)) + 0), y = f + 1 + (int) Math.round(14 * Math.sin(Math.toRadians(a)));
                c.set(x + 22, y, z, S("marble"));
            }
        }
        Random r = new Random(5);
        for (int k = 0; k < 22; k++) {
            double a = r.nextDouble() * Math.PI * 2, rr = 8 + r.nextDouble() * 28;
            int px = cx + (int) Math.round(rr * Math.cos(a)), pz = cz + (int) Math.round(rr * Math.sin(a)), h = 3 + r.nextInt(7);
            for (int y = 1; y <= h; y++) c.set(px, f + y, pz, S("coral_stone"));
            c.set(px, f + h + 1, pz, S("rune_glow"));
        }
    }

    static void observatory(Canvas c) {
        int cx = Sites.OBSERVATORY[0], cz = Sites.OBSERVATORY[1], y = Sites.OBS_Y;
        if (c.near(cx - 110, cz, 50)) {
            // the great stair up the mesa
            for (int k = 0; k <= 84; k++) {
                int x = cx - 150 + k, sy = 66 + k;
                for (int z = cz - 2; z <= cz + 2; z++) {
                    c.solid(x, sy, z, Canvas.stair(B("ancient_stone_stairs"), Direction.WEST, false));
                    groundFill(c, x, z, sy - 1, S("ancient_stone"));
                    c.air(x, sy + 1, z, x, sy + 4, z);
                }
                if (k % 8 == 0) {
                    for (int z : new int[]{cz - 3, cz + 3}) for (int h = 1; h <= 3; h++) c.set(x, sy + h, z, S("marble_pillar"));
                    c.set(x, sy + 4, cz - 3, S("rune_glow"));
                    c.set(x, sy + 4, cz + 3, S("rune_glow"));
                }
            }
        }
        if (!c.near(cx, cz, 70)) return;
        pad(c, cx, cz, 62, y, S("ancient_stone"));
        c.air(cx - 62, y + 1, cz - 62, cx + 62, y + 40, cz + 62);
        c.ring(cx, cz, 60, y, y, S("rune_glow"));
        c.decay = 0.25;
        c.salt = 21;
        // the dome
        c.cyl(cx, cz - 20, 20, y, y, S("marble_brick"));
        c.ring(cx, cz - 20, 20, y + 1, y + 9, S("marble_brick"));
        c.sphere(cx, y + 9, cz - 20, 20, S("marble"), true);
        c.air(cx - 22, y + 1, cz - 42, cx + 22, y + 1, cz - 20);
        // colonnade
        for (int k = 0; k < 18; k++) {
            int px = cx + (int) Math.round(52 * Math.cos(k * Math.PI / 9)), pz = cz + (int) Math.round(52 * Math.sin(k * Math.PI / 9));
            for (int h = 1; h <= 14; h++) c.set(px, y + h, pz, S("marble_pillar"));
            c.set(px, y + 15, pz, S("gold_trim"));
        }
        c.decay = 0;
        // telescope
        for (int h = 1; h <= 8; h++) c.solid(cx, y + h, cz - 20, S("gold_trim"));
        for (int k = 0; k < 8; k++) c.solid(cx + k, y + 8 + k / 2, cz - 20 - k, Blocks.IRON_BARS.defaultBlockState());
        c.solid(cx + 8, y + 12, cz - 28, S("star_crystal"));
        // the star plaza and the arena
        c.ring(cx + 22, cz + 22, 13, y, y, S("rune_glow"));
        c.ring(cx - 15, cz + 28, 24, y, y, S("rune_stone"));
        c.ring(cx - 15, cz + 28, 16, y, y, S("rune_glow"));
        for (int k = 0; k < 6; k++) {
            int px = cx - 15 + (int) Math.round(22 * Math.cos(k * Math.PI / 3)), pz = cz + 28 + (int) Math.round(22 * Math.sin(k * Math.PI / 3));
            for (int h = 1; h <= 10; h++) c.set(px, y + h, pz, S("rune_stone"));
            c.set(px, y + 11, pz, S("rune_glow"));
        }
        c.set(cx, y + 1, cz + 55, S("waypoint_shrine"));
    }

    static void abyss(Canvas c) {
        int cx = Sites.ABYSS[0], cz = Sites.ABYSS[1], y = Sites.ABYSS_FLOOR;
        if (!c.near(cx, cz, 160)) return;
        if (c.near(cx, cz, 62)) {
            pad(c, cx, cz, 58, y, S("ancient_stone"));
            c.air(cx - 58, y + 1, cz - 58, cx + 58, y + 30, cz + 58);
            c.ring(cx, cz, 56, y, y, S("rune_glow"));
            c.ring(cx, cz, 34, y, y, S("rune_stone"));
            c.ring(cx, cz, 30, y, y, S("rune_glow"));
            c.ring(cx, cz, 14, y, y, S("rune_glow"));
            c.decay = 0.12;
            for (int k = 0; k < 12; k++) {
                int px = cx + (int) Math.round(32 * Math.cos(k * Math.PI / 6)), pz = cz + (int) Math.round(32 * Math.sin(k * Math.PI / 6));
                for (int h = 1; h <= 14 + (k % 3) * 3; h++) c.set(px, y + h, pz, S("rune_stone"));
                c.set(px, y + 15 + (k % 3) * 3, pz, S("rune_glow"));
            }
            c.decay = 0;
            // the gate
            int gz = cz - 22;
            for (int sx : new int[]{-9, 9})
                for (int h = 1; h <= 22; h++) c.box(cx + sx - 1, y + h, gz, cx + sx + 1, y + h, gz + 1, S("rune_stone"));
            c.box(cx - 10, y + 23, gz, cx + 10, y + 25, gz + 1, S("rune_stone"));
            c.box(cx - 8, y + 1, gz, cx + 8, y + 22, gz, S("obsidian_tile"));
            c.box(cx - 3, y + 1, gz, cx + 3, y + 7, gz, S("rune_stone"));
            for (int h = 1; h <= 22; h += 3) {
                c.set(cx - 8, y + h, gz + 1, S("rune_glow"));
                c.set(cx + 8, y + h, gz + 1, S("rune_glow"));
            }
            c.set(cx, y + 1, cz + 50, S("waypoint_shrine"));
        }
    }
}
