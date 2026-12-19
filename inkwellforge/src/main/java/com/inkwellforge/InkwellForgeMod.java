package com.inkwellforge;

import com.inkwellforge.network.InkwellNetwork;
import com.inkwellforge.registry.InkwellBlockEntities;
import com.inkwellforge.registry.InkwellBlocks;
import com.inkwellforge.registry.InkwellCreativeTabs;
import com.inkwellforge.registry.InkwellEntities;
import com.inkwellforge.registry.InkwellItems;
import com.inkwellforge.selftest.InkwellServerSelfTest;
import com.inkwellforge.world.ArenaCommands;
import com.inkwellforge.world.ArenaManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.GeckoLib;

@Mod(InkwellForgeMod.MOD_ID)
public class InkwellForgeMod {
    public static final String MOD_ID = "inkwellforge";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public InkwellForgeMod() {
        GeckoLib.initialize();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        InkwellBlocks.BLOCKS.register(modBus);
        InkwellBlockEntities.BLOCK_ENTITIES.register(modBus);
        InkwellItems.ITEMS.register(modBus);
        InkwellEntities.ENTITIES.register(modBus);
        InkwellCreativeTabs.TABS.register(modBus);

        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onEntityAttributes);

        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLogout);
        MinecraftForge.EVENT_BUS.addListener(this::onLivingDeath);

        if (Boolean.getBoolean("inkwellforge.selftest")) {
            MinecraftForge.EVENT_BUS.register(InkwellServerSelfTest.class);
        }
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(InkwellNetwork::register);
        LOGGER.info("Inkwell Forge initialized — 1930s Boss Rush ready!");
    }

    private void onEntityAttributes(EntityAttributeCreationEvent event) {
        InkwellEntities.registerAttributes(event);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        ArenaCommands.register(event.getDispatcher());
    }

    private void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide()) {
            ArenaManager.tickServerPlayer(event.player);
        }
    }

    private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ArenaManager.clearPlayer(event.getEntity().getUUID());
    }

    private void onLivingDeath(LivingDeathEvent event) {
        ArenaManager.onEntityDeath(event.getEntity());
    }
}
