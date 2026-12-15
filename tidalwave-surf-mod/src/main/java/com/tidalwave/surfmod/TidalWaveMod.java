package com.tidalwave.surfmod;

import com.mojang.logging.LogUtils;
import com.tidalwave.surfmod.network.ModNetwork;
import com.tidalwave.surfmod.registry.ModEntities;
import com.tidalwave.surfmod.registry.ModItems;
import com.tidalwave.surfmod.registry.ModParticles;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(TidalWaveMod.MOD_ID)
public class TidalWaveMod {
    public static final String MOD_ID = "tidalwave";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<CreativeModeTab> SURF_TAB = CREATIVE_TABS.register("surf_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tidalwave.surf_tab"))
                    .icon(() -> new ItemStack(ModItems.BIZARRE_SURFBOARD.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.SURFBOARD.get());
                        output.accept(ModItems.PRO_SHORTBOARD.get());
                        output.accept(ModItems.BIZARRE_SURFBOARD.get());
                    })
                    .build());

    public TidalWaveMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModParticles.PARTICLES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        LOGGER.info("TidalWave Physics Surfing initialized for Minecraft 1.20.1");
    }
}
