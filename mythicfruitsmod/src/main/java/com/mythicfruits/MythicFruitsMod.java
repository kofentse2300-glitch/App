package com.mythicfruits;

import com.mythicfruits.network.ModNetwork;
import com.mythicfruits.registry.ModCreativeTabs;
import com.mythicfruits.registry.ModEntities;
import com.mythicfruits.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

@Mod(MythicFruitsMod.MOD_ID)
public class MythicFruitsMod {
    public static final String MOD_ID = "mythicfruits";

    public MythicFruitsMod() {
        GeckoLib.initialize();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModCreativeTabs.TABS.register(bus);
        bus.addListener(this::commonSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
