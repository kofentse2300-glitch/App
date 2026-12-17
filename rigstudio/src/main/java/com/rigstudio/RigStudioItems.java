package com.rigstudio;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class RigStudioItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, RigStudioMod.MOD_ID);

    public static final RegistryObject<Item> RIGGING_WAND = ITEMS.register("rigging_wand",
            () -> new RiggingWandItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    private RigStudioItems() {
    }
}
