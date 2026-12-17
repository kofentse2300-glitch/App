package com.devilfruitsmod.system;

import com.devilfruitsmod.DevilFruitsMod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Lightweight server-tick delayed task scheduler so multi-hit barrages,
 * transformation cutscenes, and delayed giant slams fire on the exact visual impact tick.
 */
public final class ScheduledTaskQueue {
    private static final class Entry {
        int ticksRemaining;
        final Runnable task;

        Entry(int ticksRemaining, Runnable task) {
            this.ticksRemaining = ticksRemaining;
            this.task = task;
        }
    }

    private static final List<Entry> QUEUE = new ArrayList<>();
    private static final List<Entry> PENDING = new ArrayList<>();
    private static boolean ticking = false;

    public static void schedule(int delayTicks, Runnable task) {
        if (task == null) return;
        Entry e = new Entry(Math.max(0, delayTicks), task);
        if (ticking) {
            PENDING.add(e);
        } else {
            QUEUE.add(e);
        }
    }

    public static void tick() {
        ticking = true;
        try {
            Iterator<Entry> it = QUEUE.iterator();
            while (it.hasNext()) {
                Entry e = it.next();
                if (e.ticksRemaining <= 0) {
                    it.remove();
                    try {
                        e.task.run();
                    } catch (Throwable t) {
                        DevilFruitsMod.LOGGER.error("ScheduledTaskQueue task failed", t);
                    }
                } else {
                    e.ticksRemaining--;
                }
            }
        } finally {
            ticking = false;
            if (!PENDING.isEmpty()) {
                QUEUE.addAll(PENDING);
                PENDING.clear();
            }
        }
    }

    public static void clear() {
        QUEUE.clear();
        PENDING.clear();
    }

    private ScheduledTaskQueue() {}
}
