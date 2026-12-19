package com.valentinemod.registry;

import com.valentinemod.armor.CupidSeraphArmorItem;
import com.valentinemod.core.ValentineConstants;
import com.valentinemod.item.CupidsBowItem;
import com.valentinemod.item.LovePotionItem;
import com.valentinemod.item.RoseBouquetItem;
import com.valentinemod.item.RoseRapierItem;
import com.valentinemod.item.ValentineKeyItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> REGISTER =
            DeferredRegister.create(ForgeRegistries.ITEMS, ValentineConstants.MOD_ID);

    // Crafting ingredients & consumables
    public static final RegistryObject<Item> ROSE_QUARTZ = REGISTER.register("rose_quartz",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> CUPID_FEATHER = REGISTER.register("cupid_feather",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> CRIMSON_PETAL = REGISTER.register("crimson_petal",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> HEART_CHOCOLATE_BOX = REGISTER.register("heart_chocolate_box",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).food(
                    new FoodProperties.Builder()
                            .nutrition(8)
                            .saturationMod(1.1f)
                            .alwaysEat()
                            .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1.0f)
                            .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 320, 0), 1.0f)
                            .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 400, 0), 1.0f)
                            .effect(() -> new MobEffectInstance(ModEffects.LOVES_GRACE.get(), 400, 0), 1.0f)
                            .build()
            )));

    public static final RegistryObject<Item> LOVE_POTION = REGISTER.register("love_potion", LovePotionItem::new);
    public static final RegistryObject<Item> VALENTINE_KEY = REGISTER.register("valentine_key", ValentineKeyItem::new);

    // 3D GeckoLib Weapons & Tools
    public static final RegistryObject<Item> CUPIDS_BOW = REGISTER.register("cupids_bow", CupidsBowItem::new);
    public static final RegistryObject<Item> ROSE_RAPIER = REGISTER.register("rose_rapier", RoseRapierItem::new);
    public static final RegistryObject<Item> ROSE_BOUQUET = REGISTER.register("rose_bouquet", RoseBouquetItem::new);

    // 3D GeckoLib Cupid's Seraph Armor
    public static final RegistryObject<Item> CUPID_HELMET = REGISTER.register("cupid_helmet",
            () -> new CupidSeraphArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> CUPID_CHESTPLATE = REGISTER.register("cupid_chestplate",
            () -> new CupidSeraphArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> CUPID_LEGGINGS = REGISTER.register("cupid_leggings",
            () -> new CupidSeraphArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> CUPID_BOOTS = REGISTER.register("cupid_boots",
            () -> new CupidSeraphArmorItem(ArmorItem.Type.BOOTS));

    // Block items
    public static final RegistryObject<Item> BLUSHING_GRASS_BLOCK = REGISTER.register("blushing_grass_block",
            () -> new BlockItem(ModBlocks.BLUSHING_GRASS_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSEWOOD_LOG = REGISTER.register("rosewood_log",
            () -> new BlockItem(ModBlocks.ROSEWOOD_LOG.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSEWOOD_PLANKS = REGISTER.register("rosewood_planks",
            () -> new BlockItem(ModBlocks.ROSEWOOD_PLANKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSEWOOD_LEAVES = REGISTER.register("rosewood_leaves",
            () -> new BlockItem(ModBlocks.ROSEWOOD_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSEWOOD_SAPLING = REGISTER.register("rosewood_sapling",
            () -> new BlockItem(ModBlocks.ROSEWOOD_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSE_PETAL_CARPET = REGISTER.register("rose_petal_carpet",
            () -> new BlockItem(ModBlocks.ROSE_PETAL_CARPET.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSE_QUARTZ_BLOCK = REGISTER.register("rose_quartz_block",
            () -> new BlockItem(ModBlocks.ROSE_QUARTZ_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSE_QUARTZ_ORE = REGISTER.register("rose_quartz_ore",
            () -> new BlockItem(ModBlocks.ROSE_QUARTZ_ORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSE_QUARTZ_CLUSTER = REGISTER.register("rose_quartz_cluster",
            () -> new BlockItem(ModBlocks.ROSE_QUARTZ_CLUSTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> HEART_LANTERN = REGISTER.register("heart_lantern",
            () -> new BlockItem(ModBlocks.HEART_LANTERN.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROSE_PILLAR = REGISTER.register("rose_pillar",
            () -> new BlockItem(ModBlocks.ROSE_PILLAR.get(), new Item.Properties()));

    private ModItems() {}
}
