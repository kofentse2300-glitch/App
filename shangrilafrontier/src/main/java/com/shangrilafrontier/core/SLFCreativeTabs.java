package com.shangrilafrontier.core;

import com.shangrilafrontier.ShangriLaFrontierMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class SLFCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ShangriLaFrontierMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> SLF_TAB = TABS.register("main", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.shangrilafrontier"))
            .icon(() -> new ItemStack(SLFItems.TOGETSU_BLADES.get()))
            .displayItems((params, out) -> {
                out.accept(SLFItems.VORPAL_CHOPPERS.get());
                out.accept(SLFItems.TOGETSU_BLADES.get());
                out.accept(SLFItems.ARADVAL_BLADE.get());
                out.accept(SLFItems.KOGETSU_KATANA.get());
                out.accept(SLFItems.LYCAGON_FANG_BLADE.get());
                out.accept(SLFItems.WEZAEMON_ODACHI.get());
                out.accept(SLFItems.CTARNIDD_ABYSS_STAFF.get());
                out.accept(SLFItems.ERISTELLA_HOLY_WATER.get());
                out.accept(SLFItems.VORPAL_MASK.get());
                out.accept(SLFItems.VORPAL_HELMET.get());
                out.accept(SLFItems.VORPAL_CHESTPLATE.get());
                out.accept(SLFItems.VORPAL_LEGGINGS.get());
                out.accept(SLFItems.VORPAL_BOOTS.get());
                out.accept(SLFItems.CLEARSKY_HELMET.get());
                out.accept(SLFItems.CLEARSKY_CHESTPLATE.get());
                out.accept(SLFItems.CLEARSKY_LEGGINGS.get());
                out.accept(SLFItems.CLEARSKY_BOOTS.get());
                out.accept(SLFItems.VORPAL_SHARD.get());
                out.accept(SLFItems.NIGHTSLAYER_FANG.get());
                out.accept(SLFItems.CLEARSKY_CORE.get());
                out.accept(SLFItems.ABYSSAL_PEARL.get());
                out.accept(SLFItems.FIRSTIA_CLAY_GRASS.get());
                out.accept(SLFItems.RAMPANT_MOSS_CLAY.get());
                out.accept(SLFItems.MARSH_SILT_CLAY.get());
                out.accept(SLFItems.RABITUZA_MARBLE_CLAY.get());
                out.accept(SLFItems.GRAVEYARD_ASH_CLAY.get());
                out.accept(SLFItems.ANCIENT_STONE_PATH.get());
                out.accept(SLFItems.VORPAL_GREAT_TREE.get());
                out.accept(SLFItems.SAKURA_CLAY_TREE.get());
                out.accept(SLFItems.RAMPANT_CANOPY_TREE.get());
                out.accept(SLFItems.LANDMARK_FIRSTIA.get());
                out.accept(SLFItems.LANDMARK_SECONDIL.get());
                out.accept(SLFItems.LANDMARK_THIRDREMA.get());
                out.accept(SLFItems.LANDMARK_RABITUZA.get());
                out.accept(SLFItems.LANDMARK_GRAVEYARD.get());
            })
            .build());

    private SLFCreativeTabs() {}
}
