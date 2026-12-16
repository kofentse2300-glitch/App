package com.apexsupercars.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class FlattenedMobTracker {
    private static final Map<Integer, Integer> FLATTENED = new HashMap<>();

    private FlattenedMobTracker() {}

    public static void flatten(int entityId, int durationTicks) {
        FLATTENED.put(entityId, durationTicks);
    }

    public static boolean isFlattened(int entityId) {
        return FLATTENED.containsKey(entityId);
    }

    public static float getFlattenAmount(int entityId) {
        Integer rem = FLATTENED.get(entityId);
        if (rem == null) return 0f;
        if (rem > 12) return 1.0f;
        return rem / 12.0f;
    }

    public static void tick() {
        if (FLATTENED.isEmpty()) return;
        Iterator<Map.Entry<Integer, Integer>> it = FLATTENED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> e = it.next();
            int next = e.getValue() - 1;
            if (next <= 0) it.remove();
            else e.setValue(next);
        }
    }

    public static void clear() {
        FLATTENED.clear();
    }
}
