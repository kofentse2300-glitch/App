package com.rigstudio;

import com.rigstudio.network.RigNetwork;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(RigStudioMod.MOD_ID)
public final class RigStudioMod {
    public static final String MOD_ID = "rigstudio";
    public static final Logger LOGGER = LoggerFactory.getLogger("RigStudio");

    public RigStudioMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        RigStudioItems.ITEMS.register(modBus);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onBuildCreativeTab);

        MinecraftForge.EVENT_BUS.register(RigStudioServerEvents.class);
        MinecraftForge.EVENT_BUS.register(RigStudioCommands.class);
        if (Boolean.getBoolean("rigstudio.selftest")) {
            MinecraftForge.EVENT_BUS.register(RigStudioSelfTest.class);
        }
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(RigNetwork::register);
    }

    private void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(RigStudioItems.RIGGING_WAND);
        }
    }
}
