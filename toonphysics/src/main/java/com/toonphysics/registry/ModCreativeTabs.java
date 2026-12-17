package com.toonphysics.registry;

import com.toonphysics.ToonPhysicsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ToonPhysicsMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> TOON_TAB = TABS.register("toon_tab", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.toonphysics"))
                    .icon(() -> new ItemStack(ModItems.GIANT_MALLET.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.GIANT_MALLET.get());
                        output.accept(ModItems.INK_BRUSH.get());
                        output.accept(ModItems.STUDIO_WRENCH.get());
                        output.accept(ModItems.TOON_CANVAS_CHECKER_ITEM.get());
                        output.accept(ModItems.TOON_CANVAS_SKY_ITEM.get());
                        output.accept(ModItems.TOON_CANVAS_WALL_ITEM.get());
                        output.accept(ModItems.TOON_CANVAS_TRIM_ITEM.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
