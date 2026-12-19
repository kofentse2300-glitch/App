package com.inkwellforge.registry;

import com.inkwellforge.InkwellForgeMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class InkwellCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, InkwellForgeMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("inkwell_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.inkwellforge"))
                    .icon(() -> new ItemStack(InkwellItems.PEASHOOTER.get()))
                    .displayItems((params, out) -> {
                        out.accept(InkwellItems.CONTRACT_KIT.get());
                        out.accept(InkwellItems.PEASHOOTER.get());
                        out.accept(InkwellItems.SPREAD_SHOT.get());
                        out.accept(InkwellItems.CHASER.get());
                        out.accept(InkwellItems.LOBBER.get());
                        out.accept(InkwellItems.RUBBER_HOSE_CHARM.get());
                        out.accept(InkwellItems.BARON_ROOT_SIGN_ITEM.get());
                        out.accept(InkwellItems.BRASS_AUTOMATON_SIGN_ITEM.get());
                        out.accept(InkwellItems.KING_ROLLER_SIGN_ITEM.get());
                        out.accept(InkwellItems.ARENA_EXIT_SIGN_ITEM.get());
                        out.accept(InkwellItems.SOUL_CONTRACT.get());
                        out.accept(InkwellItems.STAGE_FLOOR_ITEM.get());
                        out.accept(InkwellItems.STAGE_TRIM_ITEM.get());
                        out.accept(InkwellItems.STAGE_PLATFORM_ITEM.get());
                    })
                    .build());

    private InkwellCreativeTabs() {}
}
