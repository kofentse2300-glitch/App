package com.tacticalarmory;

import com.tacticalarmory.network.ModNetwork;
import com.tacticalarmory.registry.ModEntities;
import com.tacticalarmory.registry.ModItems;
import com.tacticalarmory.server.SelfTestRunner;
import com.tacticalarmory.server.ServerEvents;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod(TacticalArmoryMod.MOD_ID)
public class TacticalArmoryMod {
    public static final String MOD_ID = "tacticalarmory";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public TacticalArmoryMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModItems.CREATIVE_TABS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        modBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.register(new ServerEvents());
        if (Boolean.getBoolean("tacticalarmory.selftest")) {
            MinecraftForge.EVENT_BUS.register(new SelfTestRunner());
        }
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        LOGGER.info("Tactical Armory v2.0 ready: GeckoLib 3D guns, playerAnimator, ragdoll corpses, body-cam & fast Zalith shaders.");
    }
}
