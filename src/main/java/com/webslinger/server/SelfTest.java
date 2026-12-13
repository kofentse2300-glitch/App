package com.webslinger.server;

import com.webslinger.WebSlingerMod;
import com.webslinger.registry.ModEffects;
import com.webslinger.registry.ModEntities;
import com.webslinger.registry.ModItems;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Runs only when -Dwebslinger.selftest=true (set by the CI server run). Checks registrations, then stops. */
@Mod.EventBusSubscriber(modid = WebSlingerMod.MODID)
public final class SelfTest {
    private SelfTest() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent e) {
        if (!Boolean.getBoolean("webslinger.selftest")) return;
        boolean ok = ModItems.WEB_SHOOTERS.isPresent() && ModItems.SPIDER_SUIT.isPresent()
                && ModItems.SPIDER_MASK.isPresent() && ModEffects.WEBBED.isPresent()
                && ModEntities.WEB_BALL.isPresent();
        WebSlingerMod.LOGGER.info(ok ? "SELFTEST OK" : "SELFTEST FAILED: registry objects missing");
        e.getServer().halt(false);
    }
}
