package com.portalgun.registry;

import com.portalgun.PortalGunMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PortalGunMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> PORTAL_GUN_TAB =
        TABS.register("portalgun", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.portalgun"))
            .icon(() -> new ItemStack(ModItems.PORTAL_GUN.get()))
            .displayItems((params, output) -> output.accept(ModItems.PORTAL_GUN.get()))
            .build());

    private ModCreativeTabs() {}

    public static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.PORTAL_GUN.get());
        }
    }
}
