package com.tacticalarmory.destruction;

import net.minecraft.core.BlockPos;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientDentCache {
    private static final Map<BlockPos, BlockDentRecord> DENTS = new ConcurrentHashMap<>();

    public static void put(BlockPos pos, BlockDentRecord record) {
        if (record == null || record.remaining >= 0.999F) {
            DENTS.remove(pos.immutable());
        } else {
            DENTS.put(pos.immutable(), record);
        }
    }

    public static void remove(BlockPos pos) {
        DENTS.remove(pos);
    }

    public static Map<BlockPos, BlockDentRecord> all() {
        return DENTS;
    }

    public static void clear() {
        DENTS.clear();
    }

    private ClientDentCache() {}
}
