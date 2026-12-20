package com.jujutsukaisen.util;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Lightweight deterministic server-tick scheduler for multi-stage anime techniques
 * (Blue gravitational pull ticks, Hollow Purple charge/merge/beam sweep, Cleave barrages,
 * Fuga charge & detonation). All tasks run strictly on the main server thread.
 */
public final class ScheduledTaskQueue {
    private static final int MAX_PENDING = 512;

    private static final class ScheduledTask {
        int remainingTicks;
        final Runnable action;

        ScheduledTask(int delayTicks, Runnable action) {
            this.remainingTicks = Math.max(0, delayTicks);
            this.action = action;
        }
    }

    private static final List<ScheduledTask> TASKS = new ArrayList<>();
    private static final List<ScheduledTask> PENDING_ADD = new ArrayList<>();

    public static void schedule(int delayTicks, Runnable action) {
        if (action == null) {
            return;
        }
        if (TASKS.size() + PENDING_ADD.size() >= MAX_PENDING) {
            return;
        }
        PENDING_ADD.add(new ScheduledTask(delayTicks, action));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        if (!PENDING_ADD.isEmpty()) {
            TASKS.addAll(PENDING_ADD);
            PENDING_ADD.clear();
        }
        Iterator<ScheduledTask> it = TASKS.iterator();
        while (it.hasNext()) {
            ScheduledTask task = it.next();
            if (task.remainingTicks <= 0) {
                it.remove();
                try {
                    task.action.run();
                } catch (Throwable t) {
                    // Never allow one VFX callback to crash the server tick
                }
            } else {
                task.remainingTicks--;
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        TASKS.clear();
        PENDING_ADD.clear();
    }

    public static void clear() {
        TASKS.clear();
        PENDING_ADD.clear();
    }

    private ScheduledTaskQueue() {}
}
