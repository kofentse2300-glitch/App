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

    public static void remove(int entityId) {
        STATES.remove(entityId);
    }

    public static MobInjuryState get(int entityId) {
        return STATES.get(entityId);
    }

    public static void tickClient() {
        STATES.forEach((id, st) -> st.tick());
    }

    public static void clear() {
        STATES.clear();
    }

    private ClientInjuryCache() {}
}
