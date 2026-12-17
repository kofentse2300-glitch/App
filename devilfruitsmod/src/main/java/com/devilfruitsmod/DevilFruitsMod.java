package com.devilfruitsmod;

import com.devilfruitsmod.network.ModNetwork;
import com.devilfruitsmod.registry.ModCreativeTabs;
import com.devilfruitsmod.registry.ModItems;
import com.devilfruitsmod.system.DevilFruitCommand;
import com.devilfruitsmod.system.DevilFruitManager;
import com.devilfruitsmod.system.DevilFruitSelfTest;
import com.devilfruitsmod.system.ScheduledTaskQueue;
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

@Mod(DevilFruitsMod.MOD_ID)
public class DevilFruitsMod {
    public static final String MOD_ID = "devilfruitsmod";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public DevilFruitsMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modBus);
        ModCreativeTabs.register(modBus);
        modBus.addListener(this::onCommonSetup);

        MinecraftForge.EVENT_BUS.register(DevilFruitManager.class);
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> DevilFruitCommand.register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> DevilFruitSelfTest.start(e.getServer()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) {
                ScheduledTaskQueue.tick();
                DevilFruitManager.tickServer(e.getServer());
                DevilFruitSelfTest.tick();
            }
        });
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
