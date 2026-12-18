package com.hastemod;

import com.hastemod.command.HasteCommands;
import com.hastemod.items.ModItems;
import com.hastemod.network.HasteNetwork;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(HasteMod.MODID)
public class HasteMod {
    public static final String MODID = "hastemod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<CreativeModeTab> HASTE_TAB = CREATIVE_MODE_TABS.register("haste_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.hastemod"))
                    .icon(() -> new ItemStack(ModItems.COURIERS_BOARD.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.HASTE_COMPASS.get());
                        output.accept(ModItems.COURIERS_BOARD.get());
                        output.accept(ModItems.HIERS_JAVELIN.get());
                        output.accept(ModItems.WRAITHS_HOURGLASS.get());
                        output.accept(ModItems.SAGES_OVERDRIVE.get());
                    })
                    .build());

    public HasteMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        LOGGER.info("Haste: Broken Worlds initialized!");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(HasteNetwork::register);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        HasteCommands.register(event.getDispatcher());
    }
}
