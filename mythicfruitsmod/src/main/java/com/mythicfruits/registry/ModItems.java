package com.mythicfruits.registry;

import com.mythicfruits.MythicFruitsMod;
import com.mythicfruits.core.FruitType;
import com.mythicfruits.item.DevilFruitItem;
import com.mythicfruits.item.FormAuraArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MythicFruitsMod.MOD_ID);

    public static final RegistryObject<Item> GUM_GUM_FRUIT = ITEMS.register("gum_gum_fruit",
            () -> new DevilFruitItem(FruitType.GUM_GUM, "gum_gum_fruit"));
    public static final RegistryObject<Item> DRAGON_FRUIT = ITEMS.register("dragon_fruit",
            () -> new DevilFruitItem(FruitType.DRAGON, "dragon_fruit"));
    public static final RegistryObject<Item> MAGNET_FRUIT = ITEMS.register("magnet_fruit",
            () -> new DevilFruitItem(FruitType.MAGNET, "magnet_fruit"));
    public static final RegistryObject<Item> PHOENIX_FRUIT = ITEMS.register("phoenix_fruit",
            () -> new DevilFruitItem(FruitType.PHOENIX, "phoenix_fruit"));

    public static final RegistryObject<Item> NIKA_HAGOROMO = ITEMS.register("nika_hagoromo",
            () -> new FormAuraArmorItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, "nika_hagoromo"));
    public static final RegistryObject<Item> DRAGON_CROWN = ITEMS.register("dragon_crown",
            () -> new FormAuraArmorItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, "dragon_crown"));
    public static final RegistryObject<Item> MAGNET_RIG = ITEMS.register("magnet_rig",
            () -> new FormAuraArmorItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, "magnet_rig"));
    public static final RegistryObject<Item> PHOENIX_WINGS = ITEMS.register("phoenix_wings",
            () -> new FormAuraArmorItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, "phoenix_wings"));
}
