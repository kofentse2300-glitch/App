package com.grandlinefruits;

import com.grandlinefruits.capability.DevilFruitData;
import com.grandlinefruits.client.ClientEvents;
import com.grandlinefruits.network.NetworkHandler;
import com.grandlinefruits.registry.ModCreativeTabs;
import com.grandlinefruits.registry.ModEntities;
import com.grandlinefruits.registry.ModItems;
import com.grandlinefruits.registry.ModSounds;
import com.grandlinefruits.server.DevilFruitEvents;
import com.grandlinefruits.server.SelfTestRunner;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

@Mod(GrandLineFruitsMod.MOD_ID)
public class GrandLineFruitsMod {
    public static final String MOD_ID = "grandlinefruits";

    public GrandLineFruitsMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModSounds.register(modBus);
        ModItems.register(modBus);
        ModEntities.register(modBus);
        ModCreativeTabs.register(modBus);

        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onRegisterCapabilities);

        MinecraftForge.EVENT_BUS.register(new DevilFruitEvents());
        MinecraftForge.EVENT_BUS.register(new SelfTestRunner());

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientEvents.initModBus(modBus));
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::register);
    }

    private void onRegisterCapabilities(final RegisterCapabilitiesEvent event) {
        event.register(DevilFruitData.class);
    }
}
