package com.yonkofruits;

import com.yonkofruits.network.ModNetwork;
import com.yonkofruits.registry.ModCreativeTabs;
import com.yonkofruits.registry.ModEntities;
import com.yonkofruits.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

@Mod(YonkoFruitsMod.MOD_ID)
public class YonkoFruitsMod {
    public static final String MOD_ID = "yonkofruits";

    public YonkoFruitsMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
