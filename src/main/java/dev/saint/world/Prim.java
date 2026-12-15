package dev.saint.world;

import dev.saint.Reg;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** Building blocks for kingdoms: houses, towers, roofs, trees, ships. All draw clipped to the canvas chunk. */
final class Prim {
    private Prim() {
    }

    static Block B(String n) {
        return Reg.B.get(n).get();
    }

    static BlockState S(String n) {
        return B(n).defaultBlockState();
    }

    static final class Style {
        final BlockState wall, post, floor, trim, roof, lamp, pillar;
        final Block stair, slab;

        Style(BlockState wall, BlockState post, BlockState floor, BlockState trim, Block stair, Block slab, BlockState roof,
              BlockState lamp, BlockState pillar) {
            this.wall = wall;
            this.post = post;
            this.floor = floor;
            this.trim = trim;
            this.stair = stair;
            this.slab = slab;
            this.roof = roof;
            this.lamp = lamp;
            this.pillar = pillar;
        }
    }

    static Style sSaint(int variant) {
        String[] roofs = {"blue_roof", "red_roof", "jade_roof"};
        String r = roofs[Math.floorMod(variant, 3)];
        return new Style(S("plaster"), S("timber"), S("weathered_wood"), S("gold_trim"), B(r + "_stairs"), B(r + "_slab"), S(r), S("paper_lantern"), S("marble_pillar"));
    }

    static Style sCastle() {
        return new Style(S("marble_brick"), S("marble_pillar"), S("marble"), S("gold_trim"), B("blue_roof_stairs"), B("blue_roof_slab"), S("blue_roof"), S("paper_lantern"), S("marble_pillar"));
    }

    static Style sDocks(int v) {
        String r = Math.floorMod(v, 2) == 0 ? "blue_roof" : "weathered_wood";
        return new Style(S("weathered_wood"), S("timber"), S("weathered_wood"), S("coral_stone"), B(r + "_stairs"), B(r + "_slab"), S(r), S("paper_lantern"), S("timber"));
    }

    static Style sPeaks() {
        return new Style(S("ancient_stone"), S("gold_trim"), S("obsidian_tile"), S("ice_stone"), B("dragon_scale_stairs"), B("dragon_scale_slab"), S("dragon_scale"), S("paper_lantern"), S("gold_trim"));
    }

    static Style sForest(int v) {
        return new Style(S("living_wood"), S("timber"), S("weathered_wood"), S("glow_leaf"), B("jade_roof_stairs"), B("jade_roof_slab"), S("jade_roof"), S("paper_lantern"), S("timber"));
    }

    static Style sHell() {
        return new Style(S("obsidian_tile"), S("lacquer_pillar"), S("charred_wood"), S("lacquer"), B("dark_roof_stairs"), B("dark_roof_slab"), S("dark_roof"), S("paper_lantern"), S("lacquer_pillar"));
    }

    static Style sRuin() {
        return new Style(S("ancient_stone"), S("marble_pillar"), S("ancient_stone"), S("rune_stone"), B("ancient_stone_stairs"), B("ancient_stone_slab"), S("ancient_stone"), S("rune_glow"), S("marble_pillar"));
    }

    static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }

    /** fill a column from y downwards until something solid is met (so platforms reach the ground). */
    static void groundFill(Canvas c, int x, int z, int y, BlockState s) {
        if (!c.inside(x, z)) return;
        for (int k = 0; k < 90; k++) {
            BlockState g = c.get(x, y - k, z);
            if (!g.isAir() && g.getFluidState().isEmpty() && !g.is(net.minecraft.tags.BlockTags.LEAVES)) break;
            c.solid(x, y - k, z, s);
        }
    }

    static void pad(Canvas c, int cx, int cz, double r, int y, BlockState s) {
        if (!c.near(cx, cz, r + 1)) return;
        for (int x = Math.max((int) (cx - r), c.x0); x <= Math.min((int) (cx + r), c.x1); x++)
            for (int z = Math.max((int) (cz - r), c.z0); z <= Math.min((int) (cz + r), c.z1); z++)
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) <= r * r) groundFill(c, x, z, y, s);
    }

    static void padBox(Canvas c, int ax, int az, int bx, int bz, int y, BlockState s) {
        for (int x = Math.max(ax, c.x0); x <= Math.min(bx, c.x1); x++)
            for (int z = Math.max(az, c.z0); z <= Math.min(bz, c.z1); z++) groundFill(c, x, z, y, s);
    }

    /** pyramid roof of stairs; ridge filled with blocks. y = first roof layer. */
    static void hipRoof(Canvas c, int x0, int z0, int x1, int z1, int y, Style s) {
        hipRoof(c, x0, z0, x1, z1, y, s, 99);
    }

    static void hipRoof(Canvas c, int x0, int z0, int x1, int z1, int y, Style s, int maxLayers) {
        if (!c.near((x0 + x1) / 2.0, (z0 + z1) / 2.0, Math.max(x1 - x0, z1 - z0) / 2.0 + 2)) return;
        int i = 0;
        while (true) {
            int ax = x0 + i, bx = x1 - i, az = z0 + i, bz = z1 - i;
            if (ax > bx || az > bz) break;
            if (ax + 1 > bx - 1 || az + 1 > bz - 1 || i >= maxLayers) {
                for (int x = ax; x <= bx; x++)
                    for (int z = az; z <= bz; z++) c.set(x, y + i, z, i >= maxLayers ? s.roof : s.slab.defaultBlockState());
                break;
            }
            for (int x = ax; x <= bx; x++) {
                c.set(x, y + i, az, Canvas.stair(s.stair, Direction.NORTH, false));
                c.set(x, y + i, bz, Canvas.stair(s.stair, Direction.SOUTH, false));
            }
            for (int z = az; z <= bz; z++) {
                c.set(ax, y + i, z, Canvas.stair(s.stair, Direction.WEST, false));
                c.set(bx, y + i, z, Canvas.stair(s.stair, Direction.EAST, false));
            }
            c.set(ax, y + i, az, s.roof);
            c.set(bx, y + i, az, s.roof);
            c.set(ax, y + i, bz, s.roof);
            c.set(bx, y + i, bz, s.roof);
            // curled eaves
            if (i == 0) {
                c.set(ax - 1, y + 1, az - 1, Canvas.slab(s.slab, false));
                c.set(bx + 1, y + 1, az - 1, Canvas.slab(s.slab, false));
                c.set(ax - 1, y + 1, bz + 1, Canvas.slab(s.slab, false));
                c.set(bx + 1, y + 1, bz + 1, Canvas.slab(s.slab, false));
            }
            i++;
        }
    }

    /** a house; (x, z) is the minimum corner, g the ground (top solid) level. front is the side with the door. */
    static void house(Canvas c, int x, int z, int g, int w, int d, int h, Direction front, Style s, Random r) {
        if (!c.near(x + w / 2.0, z + d / 2.0, Math.max(w, d) / 2.0 + 3)) return;
        int x1 = x + w - 1, z1 = z + d - 1;
        c.box(x, g, z, x1, g, z1, s.floor);
        c.air(x + 1, g + 1, z + 1, x1 - 1, g + h, z1 - 1);
        c.shell(x, g + 1, z, x1, g + h, z1, s.wall);
        for (int y = g + 1; y <= g + h; y++) {
            c.set(x, y, z, s.post);
            c.set(x1, y, z, s.post);
            c.set(x, y, z1, s.post);
            c.set(x1, y, z1, s.post);
        }
        c.box(x, g + h, z, x1, g + h, z1, s.trim);
        c.air(x + 1, g + h, z + 1, x1 - 1, g + h, z1 - 1);
        // windows
        BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
        for (int k = 2; k < w - 1; k += 3) {
            c.set(x + k, g + 2, z, pane);
            c.set(x + k, g + 2, z1, pane);
        }
        for (int k = 2; k < d - 1; k += 3) {
            c.set(x, g + 2, z + k, pane);
            c.set(x1, g + 2, z + k, pane);
        }
        // door
        int dx = x + w / 2, dz = z + d / 2;
        int ox = 0, oz = 0;
        switch (front) {
            case NORTH -> {
                c.air(dx, g + 1, z, dx, g + 2, z);
                oz = -1;
                dz = z;
            }
            case SOUTH -> {
                c.air(dx, g + 1, z1, dx, g + 2, z1);
                oz = 1;
                dz = z1;
            }
            case WEST -> {
                c.air(x, g + 1, dz, x, g + 2, dz);
                ox = -1;
                dx = x;
            }
            default -> {
                c.air(x1, g + 1, dz, x1, g + 2, dz);
                ox = 1;
                dx = x1;
            }
        }
        c.set(dx + ox, g + 3, dz + oz, s.lamp);
        c.set(x + 1, g + h - 1, z + 1, s.lamp);
        if (h >= 8) c.box(x + 1, g + h / 2 + 1, z + 1, x1 - 1, g + h / 2 + 1, z1 - 1, s.floor);
        hipRoof(c, x - 1, z - 1, x1 + 1, z1 + 1, g + h + 1, s);
    }

    /** round tower with a cone roof. */
    static void tower(Canvas c, int cx, int cz, int g, double rad, int h, Style s, boolean cone) {
        if (!c.near(cx, cz, rad + 3)) return;
        c.cyl(cx, cz, rad, g, g, s.floor);
        c.air(cx - (int) rad, g + 1, cz - (int) rad, cx + (int) rad, g + h, cz + (int) rad);
        c.ring(cx, cz, rad, g + 1, g + h, s.wall);
        for (int y = g + 4; y < g + h - 2; y += 6) {
            c.set(cx + (int) rad - 1, y, cz, Blocks.GLASS_PANE.defaultBlockState());
            c.set(cx - (int) rad + 1, y, cz, Blocks.GLASS_PANE.defaultBlockState());
            c.set(cx, y, cz + (int) rad - 1, Blocks.GLASS_PANE.defaultBlockState());
            c.set(cx, y, cz - (int) rad + 1, Blocks.GLASS_PANE.defaultBlockState());
        }
        c.ring(cx, cz, rad + 1, g + h, g + h, s.trim);
        if (cone) {
            double rr = rad + 1.5;
            int y = g + h + 1;
            while (rr > 0.7) {
                c.cyl(cx, cz, rr, y, y, s.roof);
                rr -= 0.9;
                y++;
            }
            for (int k = 0; k < 4; k++) c.set(cx, y + k, cz, s.trim);
        } else {
            for (int k = 0; k < 360; k += 30) {
                int bx = cx + (int) Math.round((rad) * Math.cos(Math.toRadians(k))), bz = cz + (int) Math.round((rad) * Math.sin(Math.toRadians(k)));
                if (k % 60 == 0) c.set(bx, g + h + 1, bz, s.wall);
            }
        }
    }

    /** straight wall along x or z, thick 3, with crenellations. */
    static void wallRun(Canvas c, int x0, int z0, int x1, int z1, int g, int h, Style s) {
        c.box(x0, g, z0, x1, g + h, z1, s.wall);
        c.box(x0, g + h, z0, x1, g + h, z1, s.trim);
        boolean alongX = z0 == z1 || Math.abs(x1 - x0) > Math.abs(z1 - z0);
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++)
                if (((alongX ? x : z) & 1) == 0) c.set(x, g + h + 1, z, s.wall);
    }

    static void ringWall(Canvas c, int cx, int cz, double rad, int g, int h, Style s, int gateWidth) {
        if (!c.near(cx, cz, rad + 4)) return;
        for (int x = c.x0; x <= c.x1; x++)
            for (int z = c.z0; z <= c.z1; z++) {
                double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                if (d < rad - 1.5 || d > rad + 1.5) continue;
                boolean gate = Math.abs(x - cx) <= gateWidth || Math.abs(z - cz) <= gateWidth;
                for (int y = g + 1; y <= g + h; y++) {
                    if (gate && y <= g + 6) continue;
                    c.set(x, y, z, s.wall);
                }
                c.set(x, g + h + 1, z, s.trim);
                if (((x + z) & 1) == 0) c.set(x, g + h + 2, z, s.wall);
            }
    }

    static void lampPost(Canvas c, int x, int z, int g, Style s) {
        for (int y = g + 1; y <= g + 4; y++) c.set(x, y, z, Blocks.OAK_FENCE.defaultBlockState());
        c.set(x, g + 5, z, s.lamp);
    }

    static void leaves(Canvas c, int x, int y, int z, Random r, BlockState a, BlockState b) {
        BlockState cur = c.get(x, y, z);
        if (!cur.isAir() && !cur.is(net.minecraft.tags.BlockTags.LEAVES)) return;
        c.set(x, y, z, r.nextInt(5) == 0 ? b : a);
    }

    static BlockState leaf(Block b) {
        return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    static void blob(Canvas c, int cx, int cy, int cz, double rx, double ry, Random r, BlockState a, BlockState b) {
        if (!c.near(cx, cz, rx + 1)) return;
        for (int x = (int) (cx - rx); x <= cx + rx; x++)
            for (int z = (int) (cz - rx); z <= cz + rx; z++) {
                if (!c.inside(x, z)) continue;
                for (int y = (int) (cy - ry); y <= cy + ry; y++) {
                    double d = Math.pow((x - cx) / rx, 2) + Math.pow((y - cy) / ry, 2) + Math.pow((z - cz) / rx, 2);
                    if (d <= 1 && (d < 0.95 || r.nextInt(3) > 0)) leaves(c, x, y, z, r, a, b);
                }
            }
    }

    /** a cherry tree. */
    static void cherry(Canvas c, int x, int z, int g, Random r) {
        if (!c.near(x, z, 7)) return;
        int h = 5 + r.nextInt(3);
        for (int y = 1; y <= h; y++) c.solid(x, g + y, z, Blocks.CHERRY_LOG.defaultBlockState());
        BlockState a = leaf(Blocks.CHERRY_LEAVES), b = leaf(Blocks.CHERRY_LEAVES);
        blob(c, x, g + h + 1, z, 4.2, 3, new Random(x * 31L + z), a, b);
        blob(c, x + 2, g + h - 1, z + 1, 3, 2, new Random(x * 17L + z), a, b);
    }

    /** helix of steps round a trunk. */
    static void helix(Canvas c, int cx, int cz, int g, double rad, int h, BlockState step, double phase) {
        if (!c.near(cx, cz, rad + 4)) return;
        for (int i = 0; i < h; i++) {
            double a = phase + i * 0.17;
            for (int w = 0; w < 2; w++) {
                int x = (int) Math.round(cx + (rad + w) * Math.cos(a)), z = (int) Math.round(cz + (rad + w) * Math.sin(a));
                c.solid(x, g + i, z, step);
                c.air(x, g + i + 1, z, x, g + i + 2, z);
            }
        }
    }

    /** a giant tree. levels: heights at which a wooden deck ring (with houses) is built. */
    static void giantTree(Canvas c, int cx, int cz, int g, int h, int rad, Random r, boolean decks, Style st) {
        double reach = rad + 16;
        if (!c.near(cx, cz, Math.max(reach, h > 40 ? 22 : 12))) return;
        BlockState wood = S("living_wood"), leafA = S("glow_leaf"), leafB = leaf(Blocks.FLOWERING_AZALEA_LEAVES);
        // trunk with flared roots
        for (int y = 0; y <= h; y++) {
            double rr = rad + Math.max(0, 3 - y / 2.0) + (y > h * 0.8 ? -(y - h * 0.8) / (h * 0.2) * 1.5 : 0);
            c.cyl(cx, cz, Math.max(1.5, rr), g + y, g + y, wood);
        }
        // canopy
        Random lr = new Random(cx * 13L + cz);
        blob(c, cx, g + h, cz, rad + 12, 8, lr, leafA, leafB);
        blob(c, cx + 8, g + h - 6, cz - 5, rad + 7, 6, lr, leafA, leafB);
        blob(c, cx - 7, g + h - 8, cz + 6, rad + 7, 6, lr, leafA, leafB);
        if (decks) {
            int[] levels = {h / 3, h * 2 / 3};
            int n = 0;
            for (int lv : levels) {
                int y = g + lv;
                double dr = rad + 9;
                c.cyl(cx, cz, dr, y, y, S("weathered_wood"));
                c.air(cx - 12 - rad, y + 1, cz - 12 - rad, cx + 12 + rad, y + 6, cz + 12 + rad);
                c.cyl(cx, cz, rad + 0.5, y, y + 5, wood);
                for (int a = 0; a < 360; a += 15) {
                    int bx = (int) Math.round(cx + dr * Math.cos(Math.toRadians(a))), bz = (int) Math.round(cz + dr * Math.sin(Math.toRadians(a)));
                    c.set(bx, y + 1, bz, Blocks.OAK_FENCE.defaultBlockState());
                    if (a % 45 == 0) c.set(bx, y + 2, bz, st.lamp);
                }
                for (int k = 0; k < 2; k++) {
                    double a = Math.toRadians(90 * k + 45 + n * 60);
                    int hx = (int) Math.round(cx + (rad + 4) * Math.cos(a)) - 3, hz = (int) Math.round(cz + (rad + 4) * Math.sin(a)) - 3;
                    house(c, hx, hz, y, 7, 7, 5, Math.cos(a) > 0 ? Direction.WEST : Direction.EAST, st, r);
                }
                n++;
            }
            helix(c, cx, cz, g, rad + 1.5, h * 2 / 3 + 1, S("weathered_wood"), cx * 0.01);
        }
    }

    /** a small ship; hull along x. */
    static void ship(Canvas c, int cx, int cz, int waterY, boolean ghost) {
        if (!c.near(cx, cz, 16)) return;
        BlockState hull = S(ghost ? "charred_wood" : "weathered_wood"), sail = ghost ? S("ancient_stone") : S("plaster"), mast = S("timber");
        int len = 15;
        for (int x = -len; x <= len; x++) {
            double t = Math.abs(x) / (double) len;
            int half = (int) Math.round(3.4 * (1 - t * t * 0.8));
            for (int z = -half; z <= half; z++) {
                c.solid(cx + x, waterY, cz + z, hull);
                if (Math.abs(z) == half || Math.abs(x) >= len - 1) {
                    c.solid(cx + x, waterY + 1, cz + z, hull);
                    c.solid(cx + x, waterY + 2, cz + z, hull);
                }
                else c.solid(cx + x, waterY + 1, cz + z, S("weathered_wood"));
            }
            if (Math.abs(x) >= len - 2) c.solid(cx + x, waterY + 3, cz, hull);
        }
        c.air(cx - 12, waterY + 2, cz - 2, cx + 12, waterY + 3, cz + 2);
        for (int y = 1; y <= 16; y++) c.solid(cx, waterY + y, cz, mast);
        for (int y = 5; y <= 15; y++)
            for (int x = -(16 - y) / 2 - 1; x <= (16 - y) / 2 + 1; x++) c.set(cx + 1, waterY + y, cz + x, sail);
        c.set(cx, waterY + 17, cz, S("gold_trim"));
        c.set(cx - len, waterY + 4, cz, S("paper_lantern"));
    }
}
