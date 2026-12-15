package dev.saint.world;

import net.minecraft.util.Mth;

/** Where everything is, and the shape of the ground. All pure maths so any chunk can ask. */
public final class Sites {
    public static final int D = 600, SEA = 63, LAVA = 55;

    public enum Region {
        SAINT("Saint Capital Kingdom", "The only place where every race lives in peace", 0, 0, 70, 125),
        DOCKS("The Salty Docks", "Where fishmen and merfolk feed the realm", 0, D, 67, 110),
        PEAKS("Didan Peaks", "Dragonkin forges above the snow line", D - 150, 0, 150, 85),
        FOREST("Fairytale Forest", "Elves and dark elves among the giant trees", -D, 0, 70, 115),
        HELL("The Hellscapes", "Oni and their fires of winter", 0, -D, 60, 105);

        public final String title, subtitle;
        public final int cx, cz, y, r;

        Region(String title, String subtitle, int cx, int cz, int y, int r) {
            this.title = title;
            this.subtitle = subtitle;
            this.cx = cx;
            this.cz = cz;
            this.y = y;
            this.r = r;
        }
    }

    // special places
    public static final int[] CRATER = {-150, 120};
    public static final int[] OLD_HELL = {-170, -D - 150};           // the abandoned, haunted oni kingdom
    public static final int[] ANCIENT_CITY = {0, D + 160};            // under the lake
    public static final int[] KRAKEN_DOMAIN = {-170, D + 120};        // waterless cavern under the lake
    public static final int[] OBSERVATORY = {-460, -460};
    public static final int[] ABYSS = {460, 460};
    public static final int[] PEAK_CENTRE = {D, 0};
    public static final int CITY_FLOOR = 8, DOMAIN_FLOOR = 6;
    public static final int OBS_Y = 150, ABYSS_FLOOR = -12;

    public static Region kingdomAt(double x, double z) {
        for (Region r : Region.values()) {
            double dx = x - r.cx, dz = z - r.cz;
            if (dx * dx + dz * dz < (double) r.r * r.r) return r;
        }
        return null;
    }

    public static double dist(double x, double z, double cx, double cz) {
        return Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
    }

    public static Region nearestRegion(double x, double z) {
        Region best = Region.SAINT;
        double bd = 1e18;
        for (Region r : Region.values()) {
            double cx = r == Region.PEAKS ? PEAK_CENTRE[0] : r.cx, cz = r.cz;
            double d = dist(x, z, cx, cz);
            if (d < bd) {
                bd = d;
                best = r;
            }
        }
        return best;
    }

    // ---- noise ----
    private static double hash(int x, int z, int s) {
        long h = x * 374761393L + z * 668265263L + s * 1442695041L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    public static double rnd(int x, int z, int s) {
        return hash(x, z, s);
    }

    private static double vnoise(double x, double z, int s) {
        int xi = Mth.floor(x), zi = Mth.floor(z);
        double fx = x - xi, fz = z - zi;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = Mth.lerp(fx, hash(xi, zi, s), hash(xi + 1, zi, s));
        double b = Mth.lerp(fx, hash(xi, zi + 1, s), hash(xi + 1, zi + 1, s));
        return Mth.lerp(fz, a, b);
    }

    public static double fbm(double x, double z, int octaves, int seed) {
        double sum = 0, amp = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += vnoise(x, z, seed + i * 17) * amp;
            norm += amp;
            amp *= 0.5;
            x *= 2;
            z *= 2;
        }
        return sum / norm;
    }

    static double smooth(double a, double b, double v) {
        double t = Mth.clamp((v - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    // ---- ground ----
    public static int height(int x, int z) {
        double base = 67 + (fbm(x / 110.0, z / 110.0, 3, 1) - 0.5) * 16 + (fbm(x / 28.0, z / 28.0, 2, 2) - 0.5) * 3;
        double h = base;

        double d = dist(x, z, 0, 0);
        if (d < 270) h = Mth.lerp(1 - smooth(150, 270, d), h, 70);

        // meteor crater
        double cr = dist(x, z, CRATER[0], CRATER[1]);
        if (cr < 34) {
            double bowl = cr < 24 ? -10 * (1 - (cr / 24) * (cr / 24)) : 0;
            double rim = 2.5 * Math.exp(-Math.pow((cr - 27) / 4.0, 2));
            h += bowl + rim;
        }

        // the docks: island city in a wide lake
        double dd = dist(x, z, 0, D);
        if (dd < 330) {
            double isl = dd < 88 ? 67 : Mth.lerp(smooth(88, 150, dd), 67, 44);
            double lake = isl + (dd > 110 ? (fbm(x / 20.0, z / 20.0, 2, 5) - 0.5) * 4 : 0);
            h = Mth.lerp(1 - smooth(255, 330, dd), h, lake);
        }

        // didan peaks
        double pr = dist(x, z, PEAK_CENTRE[0], PEAK_CENTRE[1]);
        if (pr < 345) {
            double cone = 66 + Math.max(0, 190 - 0.62 * pr);
            cone += (fbm(x / 38.0, z / 38.0, 3, 5) - 0.5) * 26 * smooth(330, 60, pr + 0) ;
            h = Mth.lerp(1 - smooth(280, 345, pr), h, cone);
        }
        double sd = dist(x, z, Region.PEAKS.cx, Region.PEAKS.cz);
        if (sd < 115) h = Mth.lerp(1 - smooth(72, 112, sd), h, Region.PEAKS.y);

        // fairytale forest
        double fd = dist(x, z, -D, 0);
        if (fd < 340) {
            h = Mth.lerp(1 - smooth(110, 200, fd), h, 70 + (fbm(x / 30.0, z / 30.0, 2, 8) - 0.5) * 8);
            h = Mth.lerp(1 - smooth(100, 145, fd), h, 70);
        }

        // hellscapes
        double hd = dist(x, z, 0, -D);
        if (hd < 340) {
            double rough = 56 + Math.abs(fbm(x / 45.0, z / 45.0, 3, 11) - 0.5) * 60 + (fbm(x / 16.0, z / 16.0, 2, 12) - 0.5) * 6;
            h = Mth.lerp(1 - smooth(250, 340, hd), h, rough);
            h = Mth.lerp(1 - smooth(100, 145, hd), h, 60);
        }
        double od = dist(x, z, OLD_HELL[0], OLD_HELL[1]);
        if (od < 120) h = Mth.lerp(1 - smooth(70, 115, od), h, 60);

        // ruins: a mesa and a pit
        double md = dist(x, z, OBSERVATORY[0], OBSERVATORY[1]);
        if (md < 90) h = Mth.lerp(1 - smooth(62, 82, md), h, OBS_Y);
        double ad = dist(x, z, ABYSS[0], ABYSS[1]);
        if (ad < 150) {
            double bowl = Math.max(ABYSS_FLOOR, 66 - 0.95 * (140 - ad));
            h = Mth.lerp(1 - smooth(120, 150, ad), h, Math.min(h, bowl));
        }
        return Mth.floor(h);
    }

    /** true on the straight roads that join the capital to each kingdom. */
    public static boolean road(int x, int z) {
        int ax = Math.abs(x), az = Math.abs(z);
        if (ax <= 2 && az < D - 105 && !(z > 255 && z < D - 90)) return true;
        return az <= 2 && ax < D - 100;
    }
}
