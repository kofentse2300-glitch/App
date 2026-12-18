package com.godshand;

import com.godshand.item.GodsHandItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, GodsHandMod.MOD_ID);

    public static final RegistryObject<Item> GODS_HAND = ITEMS.register("gods_hand",
            () -> new GodsHandItem(new Item.Properties()
                    .stacksTo(1)
                    .rarity(Rarity.EPIC)
                    .fireResistant()));

    private ModItems() {}
}
