package dev.saint;

import dev.saint.world.Sites;
import net.minecraft.util.Mth;

/** One wind for the whole world. Both sides compute it from the clock, so nothing needs to be sent. */
public final class Wind {
    private Wind() {
    }

    /** blowing toward this angle, radians (0 = +x, pi/2 = +z) */
    public static double angle(double time) {
        return Math.sin(time / 2600.0) * 1.7 + Math.sin(time / 900.0 + 1.3) * 0.5 + 0.6;
    }

    /** 0 calm ... 1.5 gale, with gusts */
    public static double strength(double time) {
        double base = 0.45 + 0.25 * Math.sin(time / 3100.0 + 0.4);
        double gust = Math.max(0, Math.sin(time / 140.0) * Math.sin(time / 57.0 + 2.0)) * 0.7;
        return Mth.clamp(base + gust, 0.05, 1.5);
    }

    /** the high peaks are windier, the hellscapes sheltered */
    public static double place(double x, double y, double z) {
        double k = 1.0 + Math.max(0, y - 90) / 90.0;
        var r = Sites.nearestRegion(x, z);
        if (r == Sites.Region.PEAKS) k *= 1.5;
        if (r == Sites.Region.HELL) k *= 0.7;
        return k;
    }

    public static double vx(double time, double x, double y, double z) {
        return Math.cos(angle(time)) * strength(time) * place(x, y, z);
    }

    public static double vz(double time, double x, double y, double z) {
        return Math.sin(angle(time)) * strength(time) * place(x, y, z);
    }

    /** rising air: slopes of the Didan Peaks and the heat above the Hellscapes carry a glider up */
    public static double updraft(double x, double y, double z) {
        var r = Sites.nearestRegion(x, z);
        double d = Sites.dist(x, z, r == Sites.Region.PEAKS ? Sites.PEAK_CENTRE[0] : r.cx, r.cz);
        if (r == Sites.Region.PEAKS && d < 120) return 0.075 * (1 - d / 120.0) + 0.02;
        if (r == Sites.Region.HELL && d < 110) return 0.06 * (1 - d / 110.0) + 0.015;
        return 0;
    }

    public static String describe(double time) {
        double s = strength(time);
        return s < 0.3 ? "Calm" : s < 0.7 ? "Breeze" : s < 1.1 ? "Strong wind" : "Gale";
    }
}
