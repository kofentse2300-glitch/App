package com.mythicfruits.registry;

import com.mythicfruits.MythicFruitsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MythicFruitsMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MYTHIC_FRUITS_TAB = TABS.register("mythic_fruits_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mythicfruits"))
                    .icon(() -> new ItemStack(ModItems.GUM_GUM_FRUIT.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.GUM_GUM_FRUIT.get());
                        output.accept(ModItems.DRAGON_FRUIT.get());
                        output.accept(ModItems.MAGNET_FRUIT.get());
                        output.accept(ModItems.PHOENIX_FRUIT.get());
                        output.accept(ModItems.NIKA_HAGOROMO.get());
                        output.accept(ModItems.DRAGON_CROWN.get());
                        output.accept(ModItems.MAGNET_RIG.get());
                        output.accept(ModItems.PHOENIX_WINGS.get());
                    })
                    .build());
}
