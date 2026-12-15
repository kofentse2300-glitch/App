package dev.saint.world;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Where the rune pedestal puzzles are. Built into the world by Ruins/Cities and played by story.Puzzles. */
public final class PuzzleSites {
    public record Def(String id, String type, List<BlockPos> pedestals, BlockPos doorMin, BlockPos doorMax, int[] order) {
    }

    public static final Map<String, Def> ALL = new LinkedHashMap<>();

    private static void add(String id, String type, BlockPos door0, BlockPos door1, BlockPos... pedestals) {
        int n = pedestals.length;
        int[] order = new int[n];
        for (int i = 0; i < n; i++) order[i] = i;
        Random r = new Random(id.hashCode() * 31L + 7);
        for (int i = n - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        ALL.put(id, new Def(id, type, List.of(pedestals), door0, door1, order));
    }

    static {
        int cz = Sites.ANCIENT_CITY[1], d = Sites.D;
        int ox = Sites.OBSERVATORY[0], oz = Sites.OBSERVATORY[1];
        int ax = Sites.ABYSS[0], az = Sites.ABYSS[1];
        int fx = Sites.Region.FOREST.cx, fz = Sites.Region.FOREST.cz, px = Sites.Region.PEAKS.cx, pz = Sites.Region.PEAKS.cz;
        int hx = Sites.OLD_HELL[0], hz = Sites.OLD_HELL[1] + 34;
        add("docks_tide", "sequence", null, null, new BlockPos(-6, 68, d + 46), new BlockPos(0, 68, d + 50), new BlockPos(6, 68, d + 46));
        add("peaks_forge", "sequence", null, null, new BlockPos(px - 10, 151, pz - 6), new BlockPos(px - 10, 151, pz - 2), new BlockPos(px - 10, 151, pz + 2), new BlockPos(px - 10, 151, pz + 6));
        add("forest_grove", "sequence", null, null, new BlockPos(fx + 26, 71, fz), new BlockPos(fx, 71, fz + 26), new BlockPos(fx - 26, 71, fz), new BlockPos(fx, 71, fz - 26));
        add("hell_lanterns", "sequence", null, null, new BlockPos(hx + 12, 61, hz + 12), new BlockPos(hx - 12, 61, hz + 12), new BlockPos(hx - 12, 61, hz - 12), new BlockPos(hx + 12, 61, hz - 12));
        add("city_a", "sequence", new BlockPos(-42, 9, cz - 1), new BlockPos(-42, 12, cz + 1),
                new BlockPos(-54, 9, cz - 6), new BlockPos(-54, 9, cz - 2), new BlockPos(-54, 9, cz + 2), new BlockPos(-54, 9, cz + 6));
        add("city_b", "sequence", new BlockPos(42, 9, cz - 1), new BlockPos(42, 12, cz + 1),
                new BlockPos(54, 9, cz - 8), new BlockPos(54, 9, cz - 4), new BlockPos(54, 9, cz), new BlockPos(54, 9, cz + 4), new BlockPos(54, 9, cz + 8));
        BlockPos[] star = new BlockPos[5];
        for (int k = 0; k < 5; k++)
            star[k] = new BlockPos(ox + 22 + (int) Math.round(9 * Math.cos(k * Math.PI * 2 / 5)), 151, oz + 22 + (int) Math.round(9 * Math.sin(k * Math.PI * 2 / 5)));
        add("obs_stars", "sequence", null, null, star);
        add("abyss_elements", "elements", new BlockPos(ax - 3, -12, az - 20), new BlockPos(ax + 3, -6, az - 20),
                new BlockPos(ax - 7, -11, az - 7), new BlockPos(ax + 7, -11, az - 7), new BlockPos(ax - 7, -11, az + 7), new BlockPos(ax + 7, -11, az + 7));
    }

    public static Def at(BlockPos p) {
        for (Def d : ALL.values())
            for (BlockPos q : d.pedestals()) if (q.equals(p)) return d;
        return null;
    }

    private PuzzleSites() {
    }
}
