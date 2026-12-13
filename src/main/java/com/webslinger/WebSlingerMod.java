package com.webslinger;

import com.mojang.logging.LogUtils;
import com.webslinger.client.ClientConfig;
import com.webslinger.network.ModNetwork;
import com.webslinger.registry.ModEffects;
import com.webslinger.registry.ModEntities;
import com.webslinger.registry.ModItems;
import com.webslinger.registry.ModTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(WebSlingerMod.MODID)
public class WebSlingerMod {
    public static final String MODID = "webslinger";
    public static final Logger LOGGER = LogUtils.getLogger();

    public WebSlingerMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModTabs.TABS.register(modBus);
        ModNetwork.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
    }
}
