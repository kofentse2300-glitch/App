package com.realballistics.registry;

import com.realballistics.RealBallistics;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RealBallistics.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.realballistics"))
                    .icon(() -> new ItemStack(ModItems.M4A1_RIFLE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.M4A1_RIFLE.get());
                        output.accept(ModItems.M9_PISTOL.get());
                        output.accept(ModItems.M870_SHOTGUN.get());
                        output.accept(ModItems.RIFLE_AMMO.get());
                        output.accept(ModItems.PISTOL_AMMO.get());
                        output.accept(ModItems.SHOTGUN_SHELL.get());
                    })
                    .build());
}
