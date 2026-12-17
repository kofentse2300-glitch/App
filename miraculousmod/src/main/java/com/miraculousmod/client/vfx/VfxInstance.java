package com.miraculousmod.client.vfx;

import com.miraculousmod.core.VfxType;

public final class VfxInstance {
    public final VfxType type;
    public final double x, y, z;
    public final double dx, dy, dz;
    public final float scale;
    public final int c1, c2;
    public final int maxTicks;
    public final long seed;
    public int age;

    public VfxInstance(VfxType type, double x, double y, double z, double dx, double dy, double dz,
                       float scale, int c1, int c2, int maxTicks, long seed) {
        this.type = type;
        this.x = x; this.y = y; this.z = z;
        this.dx = dx; this.dy = dy; this.dz = dz;
        this.scale = scale;
        this.c1 = c1; this.c2 = c2;
        this.maxTicks = Math.max(1, maxTicks);
        this.seed = seed;
        this.age = 0;
    }

    public boolean isExpired() {
        return age >= maxTicks;
    }
}
