package com.webslinger.registry;

import com.webslinger.WebSlingerMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModTabs {
    private ModTabs() {}

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WebSlingerMod.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.webslinger"))
                    .icon(() -> new ItemStack(ModItems.WEB_SHOOTERS.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.WEB_SHOOTERS.get());
                        output.accept(ModItems.SPIDER_MASK.get());
                        output.accept(ModItems.SPIDER_SUIT.get());
                        output.accept(ModItems.SPIDER_PANTS.get());
                        output.accept(ModItems.SPIDER_BOOTS.get());
                    })
                    .build());
}
