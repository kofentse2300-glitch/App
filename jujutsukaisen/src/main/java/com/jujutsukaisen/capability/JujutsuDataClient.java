package com.jujutsukaisen.capability;

import net.minecraft.nbt.CompoundTag;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side mirror of PlayerJujutsuData for both the local player (HUD/camera/input)
 * and nearby tracked players (3D Cursed Energy aura and Domain visuals).
 */
public final class JujutsuDataClient {
    private static final PlayerJujutsuData LOCAL_DATA = new PlayerJujutsuData();
    private static final Map<Integer, PlayerJujutsuData> REMOTE_CACHE = new ConcurrentHashMap<>();

    public static PlayerJujutsuData getLocal() {
        return LOCAL_DATA;
    }

    public static PlayerJujutsuData getForEntityId(int entityId, int localEntityId) {
        if (entityId == localEntityId) {
            return LOCAL_DATA;
        }
        return REMOTE_CACHE.get(entityId);
    }

    public static void applySync(int entityId, int localEntityId, CompoundTag tag) {
        if (entityId == localEntityId) {
            LOCAL_DATA.loadNBTData(tag);
        } else {
            PlayerJujutsuData cached = REMOTE_CACHE.computeIfAbsent(entityId, id -> new PlayerJujutsuData());
            cached.loadNBTData(tag);
        }
    }

    public static void clear() {
        LOCAL_DATA.loadNBTData(new CompoundTag());
        REMOTE_CACHE.clear();
    }

    private JujutsuDataClient() {}
}
