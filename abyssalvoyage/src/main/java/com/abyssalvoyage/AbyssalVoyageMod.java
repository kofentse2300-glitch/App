package com.abyssalvoyage;

import com.abyssalvoyage.entity.AbyssalMantaEntity;
import com.abyssalvoyage.entity.GiantPiranhaEntity;
import com.abyssalvoyage.entity.KrakenEntity;
import com.abyssalvoyage.entity.KrakenTentacleEntity;
import com.abyssalvoyage.entity.MegalodonEntity;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.registry.ModBlocks;
import com.abyssalvoyage.registry.ModChunkGenerators;
import com.abyssalvoyage.registry.ModCreativeTabs;
import com.abyssalvoyage.registry.ModEffects;
import com.abyssalvoyage.registry.ModEntities;
import com.abyssalvoyage.registry.ModItems;
import com.abyssalvoyage.registry.ModSounds;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.GeckoLib;

@Mod(AbyssalVoyageMod.MODID)
public class AbyssalVoyageMod {
    public static final String MODID = "abyssalvoyage";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public AbyssalVoyageMod() {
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
        LOGGER.info("Abyssal Voyage ocean world, physics, GeckoLib creatures & shader pipeline initialized.");
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.KRAKEN_TENTACLE.get(), KrakenTentacleEntity.createAttributes().build());
        event.put(ModEntities.KRAKEN.get(), KrakenEntity.createAttributes().build());
        event.put(ModEntities.MEGALODON.get(), MegalodonEntity.createAttributes().build());
        event.put(ModEntities.GIANT_PIRANHA.get(), GiantPiranhaEntity.createAttributes().build());
        event.put(ModEntities.ABYSSAL_MANTA.get(), AbyssalMantaEntity.createAttributes().build());
    }
}
