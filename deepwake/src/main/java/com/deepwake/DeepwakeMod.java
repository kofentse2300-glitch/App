package com.deepwake;

import com.deepwake.entity.AbyssalMantaEntity;
import com.deepwake.entity.GiantPiranhaEntity;
import com.deepwake.entity.KrakenTentacleEntity;
import com.deepwake.entity.MegalodonEntity;
import com.deepwake.network.ModNetwork;
import com.deepwake.registry.ModBlocks;
import com.deepwake.registry.ModChunkGenerators;
import com.deepwake.registry.ModCreativeTabs;
import com.deepwake.registry.ModEffects;
import com.deepwake.registry.ModEntities;
import com.deepwake.registry.ModItems;
import com.deepwake.registry.ModSounds;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.GeckoLib;

@Mod(DeepwakeMod.MODID)
public class DeepwakeMod {
    public static final String MODID = "deepwake";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public DeepwakeMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        GeckoLib.initialize();

        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModEffects.MOB_EFFECTS.register(bus);
        ModSounds.SOUNDS.register(bus);
        ModChunkGenerators.CHUNK_GENERATORS.register(bus);
        ModCreativeTabs.TABS.register(bus);

        bus.addListener(this::commonSetup);
        bus.addListener(this::registerAttributes);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        LOGGER.info("Deepwake ocean world, physics, GeckoLib creatures & shader pipeline initialized.");
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.KRAKEN_TENTACLE.get(), KrakenTentacleEntity.createAttributes().build());
        event.put(ModEntities.MEGALODON.get(), MegalodonEntity.createAttributes().build());
        event.put(ModEntities.GIANT_PIRANHA.get(), GiantPiranhaEntity.createAttributes().build());
        event.put(ModEntities.ABYSSAL_MANTA.get(), AbyssalMantaEntity.createAttributes().build());
    }
}
