package com.devilfruitsmod.client.vfx;

import com.devilfruitsmod.core.VfxType;
import com.devilfruitsmod.network.S2CSpawnVfxPacket;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class VfxInstance {
    public final VfxType type;
    public final int ownerId;
    public final Vec3 origin;
    public final Vec3 target;
    public final float scale;
    public final int maxTicks;
    public final int colorA;
    public final int colorB;
    public final int flags;
    public final long seed;
    public int age;
    public final List<Vec3> waypoints = new ArrayList<>();

    public VfxInstance(S2CSpawnVfxPacket pkt, long seed) {
        this.type = VfxType.byOrdinal(pkt.typeOrdinal());
        this.ownerId = pkt.ownerId();
        this.origin = new Vec3(pkt.ox(), pkt.oy(), pkt.oz());
        this.target = new Vec3(pkt.tx(), pkt.ty(), pkt.tz());
        this.scale = Math.max(0.15f, pkt.scale());
        this.maxTicks = Math.max(2, pkt.durationTicks());
        this.colorA = pkt.colorA();
        this.colorB = pkt.colorB();
        this.flags = pkt.flags();
        this.seed = seed;
        if (this.type == VfxType.CULVERIN_PYTHON) {
            buildCulverinPath();
        }
    }

    private void buildCulverinPath() {
        int bends = Math.max(1, Math.min(5, (flags >> 12) & 0x7));
        Vec3 span = target.subtract(origin);
        double dist = Math.max(2.0, span.length());
        Vec3 fwd = span.normalize();
        Vec3 right = fwd.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(fwd).normalize();
        Random rng = new Random(seed);

        waypoints.add(origin);
        for (int i = 1; i <= bends; i++) {
            double frac = (double) i / (bends + 1);
            double sideSign = (i % 2 == 0) ? 1.0 : -1.0;
            double lateral = Math.min(6.2, dist * 0.24) * (0.75 + rng.nextDouble() * 0.45) * sideSign;
            double vert = (rng.nextDouble() - 0.32) * Math.min(3.8, dist * 0.16);
            Vec3 wp = origin.add(fwd.scale(dist * frac)).add(right.scale(lateral)).add(up.scale(vert));
            waypoints.add(wp);
        }
        waypoints.add(target);
    }

    public boolean hasFlag(int bit) {
        return (flags & bit) != 0;
    }

    public boolean isExpired() {
        return age >= maxTicks;
    }
}
