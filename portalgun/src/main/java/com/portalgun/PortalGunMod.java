package com.portalgun;

import com.mojang.logging.LogUtils;
import com.portalgun.network.ModNetwork;
import com.portalgun.registry.ModCreativeTabs;
import com.portalgun.registry.ModEntities;
import com.portalgun.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod(PortalGunMod.MOD_ID)
public class PortalGunMod {
    public static final String MOD_ID = "portalgun";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PortalGunMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        modBus.addListener(ModCreativeTabs::addCreative);
        ModNetwork.register();
        LOGGER.info("Aperture Portal Gun mod initialized (Forge 1.20.1)");
    }
}
