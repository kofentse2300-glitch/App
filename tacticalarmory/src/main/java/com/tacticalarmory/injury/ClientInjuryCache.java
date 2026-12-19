package com.tacticalarmory.injury;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientInjuryCache {
    private static final Map<Integer, MobInjuryState> STATES = new ConcurrentHashMap<>();

    public static void put(int entityId, MobInjuryState state) {
        if (state == null || !state.hasAnyInjury()) {
            STATES.remove(entityId);
        } else {
            STATES.put(entityId, state);
        }
    }

    public static MobInjuryState get(int entityId) {
        return STATES.get(entityId);
    }

    public static void tickClient() {
        STATES.entrySet().removeIf(e -> {
            e.getValue().tick();
            return false;
        });
    }

    public static void clear() {
        STATES.clear();
    }

    private ClientInjuryCache() {}
}
