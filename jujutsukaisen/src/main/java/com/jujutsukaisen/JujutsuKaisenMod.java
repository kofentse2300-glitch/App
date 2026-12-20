package com.jujutsukaisen;

import com.jujutsukaisen.capability.CapabilityEvents;
import com.jujutsukaisen.command.JujutsuCommand;
import com.jujutsukaisen.domain.DomainManager;
import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.registry.ModEntities;
import com.jujutsukaisen.registry.ModSounds;
import com.jujutsukaisen.technique.UtilityStateHandler;
import com.jujutsukaisen.util.ScheduledTaskQueue;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod(JujutsuKaisenMod.MOD_ID)
public final class JujutsuKaisenMod {
    public static final String MOD_ID = "jujutsukaisen";
    public static final Logger LOGGER = LogUtils.getLogger();

    public JujutsuKaisenMod() {
        GeckoLib.initialize();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        modBus.addListener(this::commonSetup);
        modBus.addListener(CapabilityEvents::onRegisterCapabilities);

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.register(CapabilityEvents.class);
        forgeBus.register(JujutsuCommand.class);
        forgeBus.register(ScheduledTaskQueue.class);
        forgeBus.register(UtilityStateHandler.class);
        forgeBus.register(DomainManager.class);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.register();
            LOGGER.info("Jujutsu Kaisen Phase 1 core networking, capabilities, and VFX foundation initialized.");
        });
    }
}
