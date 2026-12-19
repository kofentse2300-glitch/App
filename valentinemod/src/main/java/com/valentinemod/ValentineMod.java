package com.valentinemod;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.network.ModNetwork;
import com.valentinemod.registry.ModBlocks;
import com.valentinemod.registry.ModCreativeTabs;
import com.valentinemod.registry.ModEffects;
import com.valentinemod.registry.ModEntities;
import com.valentinemod.registry.ModFeatures;
import com.valentinemod.registry.ModItems;
import com.valentinemod.registry.ModParticles;
import com.valentinemod.system.ValentineEvents;
import com.valentinemod.system.ValentineSelfTest;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod(ValentineConstants.MOD_ID)
public class ValentineMod {
    public static final String MOD_ID = ValentineConstants.MOD_ID;
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public ValentineMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModEffects.REGISTER.register(modBus);
        ModParticles.REGISTER.register(modBus);
        ModBlocks.REGISTER.register(modBus);
        ModItems.REGISTER.register(modBus);
        ModEntities.REGISTER.register(modBus);
        ModFeatures.REGISTER.register(modBus);
        ModCreativeTabs.REGISTER.register(modBus);

        modBus.addListener(this::onCommonSetup);

        MinecraftForge.EVENT_BUS.register(ValentineEvents.class);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(this::onServerTick);
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        LOGGER.info("Amour & Roses initialized with GeckoLib & PlayerAnimator support.");
    }

    private void onServerStarted(final ServerStartedEvent event) {
        ValentineSelfTest.start(event.getServer());
    }

    private void onServerTick(final TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ValentineSelfTest.tick();
        }
    }
}
