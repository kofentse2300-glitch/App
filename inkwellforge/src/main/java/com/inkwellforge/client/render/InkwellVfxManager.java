package com.inkwellforge.client.render;

import com.inkwellforge.network.S2CSpawnVfxPacket;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class InkwellVfxManager {
    public static final class VfxInstance {
        public final S2CSpawnVfxPacket.Kind kind;
        public final double x, y, z;
        public final double dx, dy;
        public final int colorHex;
        public final float scale;
        public final int maxTicks;
        public int age;

        public VfxInstance(S2CSpawnVfxPacket.Kind kind, double x, double y, double z,
                           double dx, double dy, int colorHex, float scale, int maxTicks) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dx = dx;
            this.dy = dy;
            this.colorHex = colorHex;
            this.scale = scale;
            this.maxTicks = Math.max(1, maxTicks);
            this.age = 0;
        }
    }

    private static final List<VfxInstance> ACTIVE = new ArrayList<>();

    public static void spawn(S2CSpawnVfxPacket p) {
        S2CSpawnVfxPacket.Kind[] vals = S2CSpawnVfxPacket.Kind.values();
        int idx = Math.max(0, Math.min(vals.length - 1, p.kindOrdinal()));
        if (ACTIVE.size() > 140) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(new VfxInstance(vals[idx], p.x(), p.y(), p.z(), p.dx(), p.dy(), p.colorHex(), p.scale(), p.durationTicks()));
    }

    public static void tick() {
        Iterator<VfxInstance> it = ACTIVE.iterator();
        while (it.hasNext()) {
            VfxInstance v = it.next();
            v.age++;
            if (v.age >= v.maxTicks) {
                it.remove();
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static List<VfxInstance> getActive() {
        return ACTIVE;
    }

    private InkwellVfxManager() {}
}
