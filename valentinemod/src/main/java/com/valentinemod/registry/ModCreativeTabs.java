package com.valentinemod.registry;

import com.valentinemod.core.ValentineConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTER =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ValentineConstants.MOD_ID);

    public static final RegistryObject<CreativeModeTab> AMOUR_TAB = REGISTER.register("amour_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.valentinemod.amour_tab"))
                    .icon(() -> new ItemStack(ModItems.ROSE_BOUQUET.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.CUPIDS_BOW.get());
                        output.accept(ModItems.ROSE_RAPIER.get());
                        output.accept(ModItems.ROSE_BOUQUET.get());
                        output.accept(ModItems.CUPID_HELMET.get());
                        output.accept(ModItems.CUPID_CHESTPLATE.get());
                        output.accept(ModItems.CUPID_LEGGINGS.get());
                        output.accept(ModItems.CUPID_BOOTS.get());
                        output.accept(ModItems.HEART_CHOCOLATE_BOX.get());
                        output.accept(ModItems.LOVE_POTION.get());
                        output.accept(ModItems.VALENTINE_KEY.get());
                        output.accept(ModItems.ROSE_QUARTZ.get());
                        output.accept(ModItems.CUPID_FEATHER.get());
                        output.accept(ModItems.CRIMSON_PETAL.get());
                        output.accept(ModItems.BLUSHING_GRASS_BLOCK.get());
                        output.accept(ModItems.ROSEWOOD_LOG.get());
                        output.accept(ModItems.ROSEWOOD_PLANKS.get());
                        output.accept(ModItems.ROSEWOOD_LEAVES.get());
                        output.accept(ModItems.ROSEWOOD_SAPLING.get());
                        output.accept(ModItems.ROSE_PETAL_CARPET.get());
                        output.accept(ModItems.ROSE_QUARTZ_BLOCK.get());
                        output.accept(ModItems.ROSE_QUARTZ_ORE.get());
                        output.accept(ModItems.ROSE_QUARTZ_CLUSTER.get());
                        output.accept(ModItems.HEART_LANTERN.get());
                        output.accept(ModItems.ROSE_PILLAR.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
