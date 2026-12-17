package com.devilfruitsmod.registry;

import com.devilfruitsmod.DevilFruitsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DevilFruitsMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.devilfruitsmod.main"))
                    .icon(() -> new ItemStack(ModItems.GUM_GUM_FRUIT.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.GUM_GUM_FRUIT.get());
                        output.accept(ModItems.STRAW_HAT.get());
                    })
                    .build());

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }

    private ModCreativeTabs() {}
}
