package com.grandlinefruits.registry;

import com.grandlinefruits.GrandLineFruitsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GrandLineFruitsMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> GRAND_LINE_TAB = TABS.register("grandline_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grandlinefruits"))
                    .icon(() -> new ItemStack(ModItems.GUM_GUM_FRUIT.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.GUM_GUM_FRUIT.get());
                        output.accept(ModItems.STRAW_HAT.get());
                    })
                    .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
