package dev.saint.world;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.Random;

import static dev.saint.world.Prim.*;

/** Everything built on top of the bare ground: kingdoms, ruins, trees, lamps. */
public final class Builder {
    private Builder() {
    }

    public static void generate(ChunkAccess chunk) {
        Canvas c = new Canvas(chunk);
        flora(c);
        Cities.capital(c);
        Cities.docks(c);
        Cities.peaks(c);
        Cities.forest(c);
        Cities.hell(c);
        Cities.oldHell(c);
        Ruins.ancientCity(c);
        Ruins.krakenDomain(c);
        Ruins.observatory(c);
        Ruins.abyss(c);
        Ruins.crater(c);
        Ruins.pedestals(c);
    }

    private static boolean blocked(int x, int z) {
        for (Sites.Region r : Sites.Region.values()) {
            double cx = r.cx, cz = r.cz;
            if (Sites.dist(x, z, cx, cz) < r.r + 14) return true;
        }
        if (Sites.dist(x, z, Sites.PEAK_CENTRE[0], Sites.PEAK_CENTRE[1]) < 40) return true;
        if (Sites.dist(x, z, Sites.CRATER[0], Sites.CRATER[1]) < 40) return true;
        if (Sites.dist(x, z, Sites.OBSERVATORY[0], Sites.OBSERVATORY[1]) < 95) return true;
        if (Sites.dist(x, z, Sites.ABYSS[0], Sites.ABYSS[1]) < 150) return true;
        if (Sites.dist(x, z, Sites.OLD_HELL[0], Sites.OLD_HELL[1]) < 100) return true;
        return Sites.road(x, z) || Sites.road(x - 3, z) || Sites.road(x + 3, z) || Sites.road(x, z - 3) || Sites.road(x, z + 3);
    }

    private static void flora(Canvas c) {
        BlockState grass = Blocks.GRASS.defaultBlockState();
        // small plants on every grass column
        for (int x = c.x0; x <= c.x1; x++)
            for (int z = c.z0; z <= c.z1; z++) {
                double p = Sites.rnd(x, z, 902);
                if (p > 0.14) continue;
                int h = Sites.height(x, z);
                if (h <= Sites.SEA + 1 || blocked(x, z)) continue;
                Sites.Region r = Sites.nearestRegion(x, z);
                if (r == Sites.Region.HELL || (r == Sites.Region.PEAKS && h > 105)) continue;
                if (!c.get(x, h, z).is(Blocks.GRASS_BLOCK) && !c.get(x, h, z).is(Blocks.PODZOL)) continue;
                if (p < 0.012) c.set(x, h + 1, z, (p < 0.004 ? Blocks.CORNFLOWER : p < 0.008 ? Blocks.POPPY : Blocks.AZURE_BLUET).defaultBlockState());
                else c.set(x, h + 1, z, grass);
            }
        // trees
        for (int x = c.x0 - 6; x <= c.x1 + 6; x++)
            for (int z = c.z0 - 6; z <= c.z1 + 6; z++) {
                double p = Sites.rnd(x, z, 901);
                if (p > 0.0075) continue;
                int h = Sites.height(x, z);
                if (h <= Sites.SEA + 1 || blocked(x, z)) continue;
                Sites.Region r = Sites.nearestRegion(x, z);
                Random rr = new Random(x * 31L + z * 17L);
                switch (r) {
                    case SAINT, DOCKS -> cherry(c, x, z, h, rr);
                    case PEAKS -> {
                        if (h < 125 && h > 66 && p < 0.004) spruce(c, x, z, h, rr);
                    }
                    case HELL -> {
                        if (p < 0.004 && h > 56) deadTree(c, x, z, h, rr);
                    }
                    default -> {
                    }
                }
            }
        // giant trees across the whole fairy forest
        int cell = 34;
        for (int i = Math.floorDiv(c.x0 - 30, cell); i <= Math.floorDiv(c.x1 + 30, cell); i++)
            for (int j = Math.floorDiv(c.z0 - 30, cell); j <= Math.floorDiv(c.z1 + 30, cell); j++) {
                double a = Sites.rnd(i, j, 910);
                if (a > 0.7) continue;
                int x = i * cell + (int) (Sites.rnd(i, j, 911) * (cell - 8)) + 4, z = j * cell + (int) (Sites.rnd(i, j, 912) * (cell - 8)) + 4;
                if (Sites.nearestRegion(x, z) != Sites.Region.FOREST || Sites.dist(x, z, Sites.Region.FOREST.cx, Sites.Region.FOREST.cz) > 330) continue;
                int h = Sites.height(x, z);
                if (h <= Sites.SEA + 1 || blocked(x, z)) continue;
                int th = 26 + (int) (Sites.rnd(i, j, 913) * 26);
                giantTree(c, x, z, h, th, 3 + (int) (Sites.rnd(i, j, 914) * 3), new Random(i * 7L + j), th >= 40, sForest(0));
            }
        // lamps along the roads
        for (int x = c.x0; x <= c.x1; x++)
            for (int z = c.z0; z <= c.z1; z++) {
                boolean ns = Math.abs(x) == 3 && Math.floorMod(z, 40) == 0, ew = Math.abs(z) == 3 && Math.floorMod(x, 40) == 0;
                if (!(ns || ew) || !Sites.road(ns ? 0 : x, ns ? z : 0) || Sites.kingdomAt(x, z) != null) continue;
                int h = Sites.height(x, z);
                if (h <= Sites.SEA) continue;
                lampPost(c, x, z, h, sSaint(0));
            }
    }

    private static void spruce(Canvas c, int x, int z, int g, Random r) {
        if (!c.near(x, z, 5)) return;
        int h = 7 + r.nextInt(5);
        for (int y = 1; y <= h; y++) c.solid(x, g + y, z, Blocks.SPRUCE_LOG.defaultBlockState());
        BlockState leaf = leaf(Blocks.SPRUCE_LEAVES);
        for (int y = 3; y <= h + 1; y++) {
            int rad = Math.max(0, (h + 1 - y) / 2 + (y % 2 == 0 ? 1 : 0));
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++)
                    if (dx * dx + dz * dz <= rad * rad + 1 && (dx != 0 || dz != 0)) leaves(c, x + dx, g + y, z + dz, r, leaf, leaf);
        }
        c.set(x, g + h + 1, z, leaf);
    }

    private static void deadTree(Canvas c, int x, int z, int g, Random r) {
        if (!c.near(x, z, 6)) return;
        int h = 6 + r.nextInt(5);
        BlockState wood = S("charred_wood");
        for (int y = 1; y <= h; y++) c.solid(x, g + y, z, wood);
        for (int k = 0; k < 3; k++) {
            int dx = r.nextInt(3) - 1, dz = r.nextInt(3) - 1;
            int by = g + h - 1 - k * 2;
            for (int l = 1; l <= 3; l++) c.solid(x + dx * l, by + l / 2, z + dz * l, wood);
        }
    }
}
