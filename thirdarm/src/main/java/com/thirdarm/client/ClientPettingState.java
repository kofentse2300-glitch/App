package com.thirdarm.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientPettingState {
    private static final Map<Integer, Integer> PETTING_TARGETS = new ConcurrentHashMap<>();

    private ClientPettingState() {}

    public static void setPetting(int playerEntityId, int targetEntityId) {
        if (targetEntityId < 0) {
            PETTING_TARGETS.remove(playerEntityId);
        } else {
            PETTING_TARGETS.put(playerEntityId, targetEntityId);
        }
    }

    public static boolean isPetting(int playerEntityId) {
        return PETTING_TARGETS.containsKey(playerEntityId);
    }

    public static void clear() {
        PETTING_TARGETS.clear();
    }
}
