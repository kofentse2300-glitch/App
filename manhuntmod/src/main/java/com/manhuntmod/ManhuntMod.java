package com.manhuntmod;

import com.manhuntmod.command.ManhuntCommand;
import com.manhuntmod.manhunt.ManhuntServerEvents;
import com.manhuntmod.network.ModNetwork;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ManhuntMod.MODID)
public class ManhuntMod {
    public static final String MODID = "manhuntprotocol";

    public ManhuntMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModSounds.SOUNDS.register(modBus);

        ModNetwork.register();

        MinecraftForge.EVENT_BUS.register(ManhuntServerEvents.class);
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> ManhuntCommand.register(e.getDispatcher()));
    }
}
