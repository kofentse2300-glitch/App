package com.blockbody;

import com.blockbody.menu.ModMenus;
import com.blockbody.network.ModNetwork;
import com.blockbody.selftest.BlockBodySelfTest;
import com.blockbody.server.BodyCommand;
import com.blockbody.server.BodyGameplayHandler;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(BlockBodyMod.MOD_ID)
public class BlockBodyMod {
    public static final String MOD_ID = "blockbody";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BlockBodyMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModMenus.MENUS.register(modBus);
        modBus.addListener(this::onCommonSetup);

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.register(new BodyGameplayHandler());
        forgeBus.addListener(this::onRegisterCommands);
        forgeBus.addListener(this::onServerStarted);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.blockbody.client.BlockBodyClientEvents.register(modBus, forgeBus));
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        BodyCommand.register(event.getDispatcher());
    }

    private void onServerStarted(ServerStartedEvent event) {
        if (Boolean.getBoolean("blockbody.selftest")) {
            BlockBodySelfTest.run(event.getServer());
        }
    }
}
