package com.godshand.ability;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class TaskScheduler {
    public interface ServerTask {
        /** Return true when the task is finished and should be removed. */
        boolean tick();
    }

    private static final List<ServerTask> ACTIVE = new ArrayList<>();
    private static final List<ServerTask> PENDING = new ArrayList<>();

    private TaskScheduler() {}

    public static void schedule(ServerTask task) {
        PENDING.add(task);
    }

    public static void tick() {
        if (!PENDING.isEmpty()) {
            ACTIVE.addAll(PENDING);
            PENDING.clear();
        }
        Iterator<ServerTask> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (it.next().tick()) {
                it.remove();
            }
        }
    }
}
