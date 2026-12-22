package com.abyssalvoyage.registry;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.item.CapturedCreatureItem;
import com.abyssalvoyage.item.DeepseaRodItem;
import com.abyssalvoyage.item.HarpoonGunItem;
import com.abyssalvoyage.item.MythicFishItem;
import com.abyssalvoyage.item.ShipItem;
import com.abyssalvoyage.item.ShipwrightWrenchItem;
import com.abyssalvoyage.item.TranqShotgunItem;
import com.abyssalvoyage.item.TranqSniperItem;
import com.abyssalvoyage.item.TranquilizerDartItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AbyssalVoyageMod.MODID);

    public static final RegistryObject<Item> STEERING_WHEEL_ITEM = ITEMS.register("steering_wheel",
            () -> new BlockItem(ModBlocks.STEERING_WHEEL.get(), new Item.Properties()));

    public static final RegistryObject<Item> BUOYANCY_CRATE_ITEM = ITEMS.register("buoyancy_crate",
            () -> new BlockItem(ModBlocks.BUOYANCY_CRATE.get(), new Item.Properties()));

    public static final RegistryObject<Item> SHIPWRIGHT_WRENCH = ITEMS.register("shipwright_wrench",
            () -> new ShipwrightWrenchItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> PACKED_SHIP = ITEMS.register("packed_ship",
            () -> new ShipItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> DEEPSEA_ROD = ITEMS.register("deepsea_rod",
            () -> new DeepseaRodItem(new Item.Properties().stacksTo(1).durability(256).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> TRANQ_SHOTGUN = ITEMS.register("tranq_shotgun",
            () -> new TranqShotgunItem(new Item.Properties().stacksTo(1).durability(420).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> TRANQ_SNIPER = ITEMS.register("tranq_sniper",
            () -> new TranqSniperItem(new Item.Properties().stacksTo(1).durability(480).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> HARPOON_GUN = ITEMS.register("harpoon_gun",
            () -> new HarpoonGunItem(new Item.Properties().stacksTo(1).durability(360).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> TRANQ_DART = ITEMS.register("tranq_dart",
            () -> new TranquilizerDartItem(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> PIRANHA_FANG = ITEMS.register("piranha_fang",
            () -> new Item(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> PIRANHA_VENOM_GLAND = ITEMS.register("piranha_venom_gland",
            () -> new Item(new Item.Properties().stacksTo(32).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> KRAKEN_SUCKER = ITEMS.register("kraken_sucker",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> MEGALODON_TOOTH = ITEMS.register("megalodon_tooth",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> CAPTURED_CREATURE = ITEMS.register("captured_creature",
            () -> new CapturedCreatureItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> MYTHIC_FISH = ITEMS.register("mythic_fish",
            () -> new MythicFishItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)
                    .food(new FoodProperties.Builder().nutrition(8).saturationMod(1.2f).alwaysEat().build())));

    public static final RegistryObject<Item> KRAKEN_SPAWN_EGG = ITEMS.register("kraken_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.KRAKEN_TENTACLE, 0x3B1D5E, 0xC084FC, new Item.Properties()));

    public static final RegistryObject<Item> MEGALODON_SPAWN_EGG = ITEMS.register("megalodon_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.MEGALODON, 0x334155, 0xE2E8F0, new Item.Properties()));

    public static final RegistryObject<Item> PIRANHA_SPAWN_EGG = ITEMS.register("piranha_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.GIANT_PIRANHA, 0x7F1D1D, 0xF59E0B, new Item.Properties()));

    public static final RegistryObject<Item> MANTA_SPAWN_EGG = ITEMS.register("manta_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ABYSSAL_MANTA, 0x0F766E, 0x5EEAD4, new Item.Properties()));

    public static final RegistryObject<Item> DIVING_HELMET = ITEMS.register("diving_helmet",
            () -> new net.minecraft.world.item.ArmorItem(com.abyssalvoyage.item.DivingArmor.INSTANCE,
                    net.minecraft.world.item.ArmorItem.Type.HELMET, new Item.Properties()));

    public static final RegistryObject<Item> DIVING_SUIT = ITEMS.register("diving_suit",
            () -> new net.minecraft.world.item.ArmorItem(com.abyssalvoyage.item.DivingArmor.INSTANCE,
                    net.minecraft.world.item.ArmorItem.Type.CHESTPLATE, new Item.Properties()));

    public static final RegistryObject<Item> TETHER_ROPE = ITEMS.register("tether_rope",
            () -> new com.abyssalvoyage.item.TetherRopeItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> UNDERWATER_SCOOTER = ITEMS.register("underwater_scooter",
            () -> new com.abyssalvoyage.item.UnderwaterScooterItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    private ModItems() {}
}
