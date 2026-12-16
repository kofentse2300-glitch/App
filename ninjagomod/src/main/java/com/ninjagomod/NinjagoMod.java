package com.ninjagomod;

import com.ninjagomod.config.NinjagoConfig;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.registry.ModBlocks;
import com.ninjagomod.registry.ModCreativeTabs;
import com.ninjagomod.registry.ModEntities;
import com.ninjagomod.registry.ModItems;
import com.ninjagomod.registry.ModParticles;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

@Mod(NinjagoMod.MOD_ID)
public class NinjagoMod {
    public static final String MOD_ID = "ninjagomod";

    public NinjagoMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        GeckoLib.initialize();

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, NinjagoConfig.SERVER_SPEC, "ninjagomod-server.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, NinjagoConfig.CLIENT_SPEC, "ninjagomod-client.toml");

        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModEntities.register(modBus);
        ModParticles.register(modBus);
        ModCreativeTabs.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener(this::registerCapabilities);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    private void registerCapabilities(final RegisterCapabilitiesEvent event) {
        event.register(PlayerNinjagoData.class);
    }
}
