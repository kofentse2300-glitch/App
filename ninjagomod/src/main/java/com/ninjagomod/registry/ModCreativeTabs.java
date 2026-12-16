package com.ninjagomod.registry;

import com.ninjagomod.NinjagoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NinjagoMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> NINJAGO_TAB = TABS.register("ninjago_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.ninjagomod"))
                    .icon(() -> new ItemStack(ModItems.SWORD_OF_FIRE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.BOOK_OF_SPINJITZU.get());
                        output.accept(ModItems.SWORD_OF_FIRE.get());
                        output.accept(ModItems.NUNCHUCKS_OF_LIGHTNING.get());
                        output.accept(ModItems.SCYTHE_OF_QUAKES.get());
                        output.accept(ModItems.SHURIKENS_OF_ICE.get());
                        output.accept(ModItems.GOLDEN_MEGA_WEAPON.get());
                        output.accept(ModItems.DARK_MEGA_WEAPON.get());

                        output.accept(ModItems.UNDERWORLD_KEY.get());
                        output.accept(ModItems.NEVER_REALM_KEY.get());
                        output.accept(ModItems.DARK_ISLAND_KEY.get());
                        output.accept(ModItems.NINJAGO_RETURN_SCROLL.get());

                        output.accept(ModItems.FIRE_GI_HELMET.get());
                        output.accept(ModItems.FIRE_GI_CHESTPLATE.get());
                        output.accept(ModItems.FIRE_GI_LEGGINGS.get());
                        output.accept(ModItems.FIRE_GI_BOOTS.get());

                        output.accept(ModItems.LIGHTNING_GI_HELMET.get());
                        output.accept(ModItems.LIGHTNING_GI_CHESTPLATE.get());
                        output.accept(ModItems.LIGHTNING_GI_LEGGINGS.get());
                        output.accept(ModItems.LIGHTNING_GI_BOOTS.get());

                        output.accept(ModItems.EARTH_GI_HELMET.get());
                        output.accept(ModItems.EARTH_GI_CHESTPLATE.get());
                        output.accept(ModItems.EARTH_GI_LEGGINGS.get());
                        output.accept(ModItems.EARTH_GI_BOOTS.get());

                        output.accept(ModItems.ICE_GI_HELMET.get());
                        output.accept(ModItems.ICE_GI_CHESTPLATE.get());
                        output.accept(ModItems.ICE_GI_LEGGINGS.get());
                        output.accept(ModItems.ICE_GI_BOOTS.get());

                        output.accept(ModItems.GOLDEN_MASTER_HELMET.get());
                        output.accept(ModItems.GOLDEN_MASTER_CHESTPLATE.get());
                        output.accept(ModItems.GOLDEN_MASTER_LEGGINGS.get());
                        output.accept(ModItems.GOLDEN_MASTER_BOOTS.get());

                        output.accept(ModItems.PAGODA_ROOF_TILE_ITEM.get());
                        output.accept(ModItems.JADE_TEMPLE_STONE_ITEM.get());
                        output.accept(ModItems.NINJAGO_LANTERN_ITEM.get());
                        output.accept(ModItems.DARK_ISLAND_STONE_ITEM.get());
                        output.accept(ModItems.REALM_GATE_FRAME_ITEM.get());

                        output.accept(ModItems.LEGO_NPC_SPAWN_EGG.get());
                        output.accept(ModItems.GARMADON_SPAWN_EGG.get());
                    })
                    .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }

    private ModCreativeTabs() {}
}
