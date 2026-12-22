package com.abyssalvoyage.registry;

import com.abyssalvoyage.AbyssalVoyageMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AbyssalVoyageMod.MODID);

    public static final RegistryObject<CreativeModeTab> ABYSSALVOYAGE_TAB = TABS.register("abyssalvoyage_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.abyssalvoyage"))
                    .icon(() -> new ItemStack(ModItems.SHIPWRIGHT_WRENCH.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.SHIPWRIGHT_WRENCH.get());
                        output.accept(ModItems.STEERING_WHEEL_ITEM.get());
                        output.accept(ModItems.BUOYANCY_CRATE_ITEM.get());
                        output.accept(ModItems.PACKED_SHIP.get());
                        output.accept(ModItems.DIVING_HELMET.get());
                        output.accept(ModItems.DIVING_SUIT.get());
                        output.accept(ModItems.TETHER_ROPE.get());
                        output.accept(ModItems.UNDERWATER_SCOOTER.get());
                        output.accept(ModItems.DEEPSEA_ROD.get());
                        output.accept(ModItems.TRANQ_SHOTGUN.get());
                        output.accept(ModItems.TRANQ_SNIPER.get());
                        output.accept(ModItems.HARPOON_GUN.get());
                        output.accept(ModItems.TRANQ_DART.get());
                        output.accept(ModItems.PIRANHA_FANG.get());
                        output.accept(ModItems.PIRANHA_VENOM_GLAND.get());
                        output.accept(ModItems.MEGALODON_TOOTH.get());
                        output.accept(ModItems.KRAKEN_SUCKER.get());
                        output.accept(ModItems.MYTHIC_FISH.get());
                        output.accept(ModItems.KRAKEN_SPAWN_EGG.get());
                        output.accept(ModItems.MEGALODON_SPAWN_EGG.get());
                        output.accept(ModItems.PIRANHA_SPAWN_EGG.get());
                        output.accept(ModItems.MANTA_SPAWN_EGG.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
