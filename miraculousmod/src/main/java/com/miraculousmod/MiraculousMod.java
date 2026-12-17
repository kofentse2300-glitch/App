package com.miraculousmod;

import com.miraculousmod.network.ModNetwork;
import com.miraculousmod.registry.ModCreativeTabs;
import com.miraculousmod.registry.ModEntities;
import com.miraculousmod.registry.ModItems;
import com.miraculousmod.system.MiraculousCommand;
import com.miraculousmod.system.MiraculousManager;
import com.miraculousmod.system.MiraculousSelfTest;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod(MiraculousMod.MOD_ID)
public class MiraculousMod {
    public static final String MOD_ID = "miraculousmod";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public MiraculousMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modBus);
        ModEntities.register(modBus);
        ModCreativeTabs.register(modBus);
        modBus.addListener(this::onCommonSetup);

        MinecraftForge.EVENT_BUS.register(MiraculousManager.class);
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> MiraculousCommand.register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> MiraculousSelfTest.start(e.getServer()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) {
                MiraculousManager.tickWorldEffects(e.getServer());
                MiraculousSelfTest.tick();
            }
        });
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
