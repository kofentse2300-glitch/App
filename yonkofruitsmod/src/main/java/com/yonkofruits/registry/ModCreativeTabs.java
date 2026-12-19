package com.yonkofruits.registry;

import com.yonkofruits.YonkoFruitsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, YonkoFruitsMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> YONKO_TAB = TABS.register("yonko_fruits",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.yonkofruits"))
                    .icon(() -> new ItemStack(ModItems.GUM_NIKA_FRUIT.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.GUM_NIKA_FRUIT.get());
                        output.accept(ModItems.DRAGON_FRUIT.get());
                        output.accept(ModItems.MAGNET_FRUIT.get());
                        output.accept(ModItems.PHOENIX_FRUIT.get());
                        output.accept(ModItems.SEA_PRISM_SHARD.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
