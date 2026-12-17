package com.miraculousmod.client.vfx;

import com.miraculousmod.core.VfxType;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ClientVfxManager {
    private static final int MAX_ACTIVE = 180;
    private static final List<VfxInstance> ACTIVE = new CopyOnWriteArrayList<>();
    private static long seedSeq = 1L;

    public static void spawn(VfxType type, double x, double y, double z, double dx, double dy, double dz,
                             float scale, int c1, int c2, int ticks) {
        if (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(new VfxInstance(type, x, y, z, dx, dy, dz, scale, c1, c2, ticks, seedSeq++));
    }

    public static void tick() {
        ACTIVE.removeIf(v -> { v.age++; return v.isExpired(); });
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static List<VfxInstance> all() {
        return ACTIVE;
    }
}
