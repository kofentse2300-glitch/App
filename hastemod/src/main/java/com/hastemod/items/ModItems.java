package com.hastemod.items;

import com.hastemod.HasteMod;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, HasteMod.MODID);

    public static final RegistryObject<Item> HASTE_COMPASS = ITEMS.register("haste_compass",
            () -> new HasteAbilityItem("START", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> COURIERS_BOARD = ITEMS.register("couriers_board",
            () -> new HasteAbilityItem("R", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> HIERS_JAVELIN = ITEMS.register("hiers_javelin",
            () -> new HasteAbilityItem("G", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> WRAITHS_HOURGLASS = ITEMS.register("wraiths_hourglass",
            () -> new HasteAbilityItem("Z", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SAGES_OVERDRIVE = ITEMS.register("sages_overdrive",
            () -> new HasteAbilityItem("C", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
}
