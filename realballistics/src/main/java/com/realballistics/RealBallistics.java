package com.realballistics;

import com.mojang.logging.LogUtils;
import com.realballistics.client.ClientSetup;
import com.realballistics.command.RealBallisticsCommand;
import com.realballistics.network.NetworkHandler;
import com.realballistics.physics.BlockDentManager;
import com.realballistics.registry.ModCreativeTabs;
import com.realballistics.registry.ModEntities;
import com.realballistics.registry.ModItems;
import com.realballistics.trauma.MobTraumaManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(RealBallistics.MOD_ID)
public class RealBallistics {
    public static final String MOD_ID = "realballistics";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RealBallistics() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(MobTraumaManager.class);
        MinecraftForge.EVENT_BUS.register(BlockDentManager.class);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSetup.init(modEventBus));
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::register);
        LOGGER.info("RealBallistics initialized.");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        RealBallisticsCommand.register(event.getDispatcher());
    }
}
