package dev.regen;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.apache.logging.log4j.LogManager;

/** Used only by the build server: proves a dedicated server boots with the mod, then stops it. */
public final class SelfTest {
    private static int ticks = -1;

    @SubscribeEvent
    public static void started(ServerStartedEvent e) {
        if (Boolean.getBoolean("regenesis.selftest")) ticks = 0;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (ticks < 0 || e.phase != TickEvent.Phase.END) return;
        if (++ticks == 60) {
            LogManager.getLogger().info("SELFTEST OK: dedicated server runs with regenesis loaded");
            e.getServer().halt(false);
        }
    }
}
