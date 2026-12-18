package com.shangrilafrontier;

import com.shangrilafrontier.core.SLFBlockEntities;
import com.shangrilafrontier.core.SLFBlocks;
import com.shangrilafrontier.core.SLFCreativeTabs;
import com.shangrilafrontier.core.SLFEffects;
import com.shangrilafrontier.core.SLFEntities;
import com.shangrilafrontier.core.SLFItems;
import com.shangrilafrontier.network.SLFNetwork;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(ShangriLaFrontierMod.MOD_ID)
public class ShangriLaFrontierMod {
    public static final String MOD_ID = "shangrilafrontier";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public ShangriLaFrontierMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        SLFBlocks.BLOCKS.register(modBus);
        SLFBlockEntities.BLOCK_ENTITIES.register(modBus);
        SLFItems.ITEMS.register(modBus);
        SLFEntities.ENTITY_TYPES.register(modBus);
        SLFEffects.EFFECTS.register(modBus);
        SLFCreativeTabs.TABS.register(modBus);
        modBus.addListener(this::commonSetup);
        modBus.addListener(SLFEntities::registerAttributes);
        LOGGER.info("Shangri-La Frontier: Seven Colossi initialized.");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(SLFNetwork::register);
    }
}
