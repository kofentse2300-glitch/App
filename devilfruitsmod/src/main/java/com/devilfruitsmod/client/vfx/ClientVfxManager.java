package com.devilfruitsmod.client.vfx;

import com.devilfruitsmod.network.S2CSpawnVfxPacket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public final class ClientVfxManager {
    private static final int MAX_ACTIVE = 96;
    private static final List<VfxInstance> LIST = new ArrayList<>();
    private static long seedCounter = 1L;

    public static void spawn(S2CSpawnVfxPacket pkt) {
        if (LIST.size() >= MAX_ACTIVE) {
            LIST.remove(0);
        }
        LIST.add(new VfxInstance(pkt, seedCounter++ * 2654435761L));
    }

    public static void tick() {
        Iterator<VfxInstance> it = LIST.iterator();
        while (it.hasNext()) {
            VfxInstance v = it.next();
            v.age++;
            if (v.isExpired()) {
                it.remove();
            }
        }
    }

    public static List<VfxInstance> all() {
        return Collections.unmodifiableList(LIST);
    }

    public static void clear() {
        LIST.clear();
    }

    private ClientVfxManager() {}
}
