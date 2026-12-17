package com.miraculousmod.registry;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.core.MiraculousType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MiraculousMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MIRACULOUS_TAB = TABS.register("miraculous", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.miraculousmod.miraculous"))
            .icon(() -> new ItemStack(ModItems.MIRACLE_BOX.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.MIRACLE_BOX.get());
                for (MiraculousType type : MiraculousType.values()) {
                    output.accept(ModItems.JEWELS.get(type).get());
                }
                for (MiraculousType type : MiraculousType.values()) {
                    output.accept(ModItems.WEAPONS.get(type).get());
                }
            })
            .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
