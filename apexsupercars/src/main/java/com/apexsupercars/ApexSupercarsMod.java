package com.apexsupercars;

import com.apexsupercars.network.ModNetwork;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(ApexSupercarsMod.MODID)
public class ApexSupercarsMod {
    public static final String MODID = "apexsupercars";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<CreativeModeTab> APEX_TAB = TABS.register("apex_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.apexsupercars"))
                    .icon(() -> new ItemStack(ModItems.SUPERCAR_CRIMSON.get()))
                    .displayItems((params, out) -> {
                        out.accept(ModItems.SUPERCAR_CRIMSON.get());
                        out.accept(ModItems.SUPERCAR_OBSIDIAN.get());
                        out.accept(ModItems.SUPERCAR_COBALT.get());
                        out.accept(ModItems.FUEL_CAN.get());
                        out.accept(ModItems.REPAIR_KIT.get());
                        out.accept(ModItems.CAR_WRENCH.get());
                    })
                    .build());

    public ApexSupercarsMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        TABS.register(modBus);

        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, com.apexsupercars.ModConfig.CLIENT_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, com.apexsupercars.ModConfig.COMMON_SPEC);

        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
