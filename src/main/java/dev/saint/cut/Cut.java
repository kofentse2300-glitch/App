package dev.saint.cut;

import dev.saint.net.Net;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** A camera script, built from a few verbs: go somewhere, orbit something, say something. */
public final class Cut {
    final List<Net.Key> keys = new ArrayList<>();
    final List<Net.Cap> caps = new ArrayList<>();
    String title = "", sub = "";
    int titleAt = 40, titleDur = 90, total;

    /** the camera reaches `pos` looking at `look` after `ticks` ticks (the first key is where it starts) */
    public Cut at(Vec3 pos, Vec3 look, int ticks, float fov) {
        keys.add(new Net.Key(pos.x, pos.y, pos.z, look.x, look.y, look.z, fov, keys.isEmpty() ? 0 : ticks));
        total += keys.size() == 1 ? 0 : ticks;
        return this;
    }

    public Cut hold(int ticks) {
        Net.Key k = keys.get(keys.size() - 1);
        keys.add(new Net.Key(k.x(), k.y(), k.z(), k.lx(), k.ly(), k.lz(), k.fov(), ticks));
        total += ticks;
        return this;
    }

    /** circle around `center`; degrees measured from +x towards +z */
    public Cut orbit(Vec3 center, double radius, double height, double fromDeg, double toDeg, int ticks, double lookDy, float fov) {
        int n = Math.max(2, ticks / 10);
        for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(fromDeg + (toDeg - fromDeg) * i / n);
            Vec3 pos = center.add(Math.cos(a) * radius, height, Math.sin(a) * radius);
            at(pos, center.add(0, lookDy, 0), i == 0 ? 0 : ticks / n, fov);
        }
        return this;
    }

    public Cut say(String text, int from, int dur) {
        caps.add(new Net.Cap(text, from, dur));
        return this;
    }

    public Cut title(String t, String s, int at, int dur) {
        title = t;
        sub = s;
        titleAt = at;
        titleDur = dur;
        return this;
    }

    public int total() {
        return Math.max(total, 20);
    }

    Net.Cutscene packet(int style) {
        return new Net.Cutscene(style, keys, caps, title, sub, titleAt, titleDur, total());
    }
}
