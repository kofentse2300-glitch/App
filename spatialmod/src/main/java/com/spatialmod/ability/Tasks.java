package com.spatialmod.ability;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class Tasks {
    private record Entry(ResourceKey<Level> dim, Task task) {
    }

    private static final List<Entry> ACTIVE = new ArrayList<>();

    private Tasks() {
    }

    public static void add(ServerLevel level, Task t) {
        ACTIVE.add(new Entry(level.dimension(), t));
    }

    public static void tick(ServerLevel level) {
        Iterator<Entry> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (e.dim() != level.dimension()) continue;
            boolean done;
            try {
                done = e.task().tick(level);
            } catch (Exception ex) {
                done = true;
            }
            if (done) it.remove();
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
