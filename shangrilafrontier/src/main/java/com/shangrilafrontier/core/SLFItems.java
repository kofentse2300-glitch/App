package com.shangrilafrontier.core;

import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.item.EristellaHolyWaterItem;
import com.shangrilafrontier.item.SLFArmorItem;
import com.shangrilafrontier.item.SLFWeaponItem;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SLFItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, ShangriLaFrontierMod.MOD_ID);

    public static final Tier VORPAL_TIER = new SimpleTier(4, 1800, 9.5f, 5.0f, 18);
    public static final Tier COLOSSUS_TIER = new SimpleTier(5, 2400, 11.0f, 7.5f, 22);

    public static final ArmorMaterial VORPAL_ARMOR = new SimpleArmor("shangrilafrontier:vorpal", 28, new int[]{3, 6, 7, 3}, 15, 1.5f);
    public static final ArmorMaterial CLEARSKY_ARMOR = new SimpleArmor("shangrilafrontier:clearsky", 38, new int[]{4, 7, 9, 4}, 20, 3.0f);

    // Weapons
    public static final RegistryObject<Item> VORPAL_CHOPPERS = ITEMS.register("vorpal_choppers",
        () -> new SLFWeaponItem(VORPAL_TIER, 5, -1.6f, SLFWeaponItem.WeaponKind.VORPAL_CHOPPERS));
    public static final RegistryObject<Item> TOGETSU_BLADES = ITEMS.register("togetsu_blades",
        () -> new SLFWeaponItem(COLOSSUS_TIER, 7, -1.5f, SLFWeaponItem.WeaponKind.TOGETSU));
    public static final RegistryObject<Item> ARADVAL_BLADE = ITEMS.register("aradval_blade",
        () -> new SLFWeaponItem(COLOSSUS_TIER, 10, -2.5f, SLFWeaponItem.WeaponKind.ARADVAL));
    public static final RegistryObject<Item> KOGETSU_KATANA = ITEMS.register("kogetsu_katana",
        () -> new SLFWeaponItem(VORPAL_TIER, 6, -1.8f, SLFWeaponItem.WeaponKind.KOGETSU));
    public static final RegistryObject<Item> LYCAGON_FANG_BLADE = ITEMS.register("lycagon_fang_blade",
        () -> new SLFWeaponItem(COLOSSUS_TIER, 8, -2.0f, SLFWeaponItem.WeaponKind.LYCAGON_FANG));
    public static final RegistryObject<Item> WEZAEMON_ODACHI = ITEMS.register("wezaemon_odachi",
        () -> new SLFWeaponItem(COLOSSUS_TIER, 9, -2.2f, SLFWeaponItem.WeaponKind.WEZAEMON_ODACHI));
    public static final RegistryObject<Item> CTARNIDD_ABYSS_STAFF = ITEMS.register("ctarnidd_abyss_staff",
        () -> new SLFWeaponItem(COLOSSUS_TIER, 6, -2.0f, SLFWeaponItem.WeaponKind.CTARNIDD_STAFF));

    // Consumables & Materials
    public static final RegistryObject<Item> ERISTELLA_HOLY_WATER = ITEMS.register("eristella_holy_water", EristellaHolyWaterItem::new);
    public static final RegistryObject<Item> VORPAL_SHARD = ITEMS.register("vorpal_shard", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> NIGHTSLAYER_FANG = ITEMS.register("nightslayer_fang", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CLEARSKY_CORE = ITEMS.register("clearsky_core", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ABYSSAL_PEARL = ITEMS.register("abyssal_pearl", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STORY_TOME = ITEMS.register("story_tome", () -> new Item(new Item.Properties().stacksTo(1)));

    // Armor
    public static final RegistryObject<Item> VORPAL_MASK = ITEMS.register("vorpal_mask",
        () -> new SLFArmorItem(VORPAL_ARMOR, ArmorItem.Type.HELMET, true, "Iconic blue bird mask — symbol of the Vorpal Hunter."));
    public static final RegistryObject<Item> VORPAL_HELMET = ITEMS.register("vorpal_helmet",
        () -> new SLFArmorItem(VORPAL_ARMOR, ArmorItem.Type.HELMET, false, "Lightweight Rabituza hood."));
    public static final RegistryObject<Item> VORPAL_CHESTPLATE = ITEMS.register("vorpal_chestplate",
        () -> new SLFArmorItem(VORPAL_ARMOR, ArmorItem.Type.CHESTPLATE, false, "Agility-tuned leather & Vorpal plate."));
    public static final RegistryObject<Item> VORPAL_LEGGINGS = ITEMS.register("vorpal_leggings",
        () -> new SLFArmorItem(VORPAL_ARMOR, ArmorItem.Type.LEGGINGS, false, "Tailored for rapid evasions."));
    public static final RegistryObject<Item> VORPAL_BOOTS = ITEMS.register("vorpal_boots",
        () -> new SLFArmorItem(VORPAL_ARMOR, ArmorItem.Type.BOOTS, false, "Silent stepping boots."));

    public static final RegistryObject<Item> CLEARSKY_HELMET = ITEMS.register("clearsky_helmet",
        () -> new SLFArmorItem(CLEARSKY_ARMOR, ArmorItem.Type.HELMET, false, "Ancient kabuto inspired by Wezaemon."));
    public static final RegistryObject<Item> CLEARSKY_CHESTPLATE = ITEMS.register("clearsky_chestplate",
        () -> new SLFArmorItem(CLEARSKY_ARMOR, ArmorItem.Type.CHESTPLATE, false, "Mechanized samurai cuirass."));
    public static final RegistryObject<Item> CLEARSKY_LEGGINGS = ITEMS.register("clearsky_leggings",
        () -> new SLFArmorItem(CLEARSKY_ARMOR, ArmorItem.Type.LEGGINGS, false, "Articulated tassets of the Tombguard."));
    public static final RegistryObject<Item> CLEARSKY_BOOTS = ITEMS.register("clearsky_boots",
        () -> new SLFArmorItem(CLEARSKY_ARMOR, ArmorItem.Type.BOOTS, false, "Sky-grounded greaves."));

    // Block items
    public static final RegistryObject<Item> FIRSTIA_CLAY_GRASS = blockItem("firstia_clay_grass", SLFBlocks.FIRSTIA_CLAY_GRASS);
    public static final RegistryObject<Item> RAMPANT_MOSS_CLAY = blockItem("rampant_moss_clay", SLFBlocks.RAMPANT_MOSS_CLAY);
    public static final RegistryObject<Item> MARSH_SILT_CLAY = blockItem("marsh_silt_clay", SLFBlocks.MARSH_SILT_CLAY);
    public static final RegistryObject<Item> RABITUZA_MARBLE_CLAY = blockItem("rabituza_marble_clay", SLFBlocks.RABITUZA_MARBLE_CLAY);
    public static final RegistryObject<Item> GRAVEYARD_ASH_CLAY = blockItem("graveyard_ash_clay", SLFBlocks.GRAVEYARD_ASH_CLAY);
    public static final RegistryObject<Item> ANCIENT_STONE_PATH = blockItem("ancient_stone_path", SLFBlocks.ANCIENT_STONE_PATH);
    public static final RegistryObject<Item> VORPAL_GREAT_TREE = blockItem("vorpal_great_tree", SLFBlocks.VORPAL_GREAT_TREE);
    public static final RegistryObject<Item> SAKURA_CLAY_TREE = blockItem("sakura_clay_tree", SLFBlocks.SAKURA_CLAY_TREE);
    public static final RegistryObject<Item> RAMPANT_CANOPY_TREE = blockItem("rampant_canopy_tree", SLFBlocks.RAMPANT_CANOPY_TREE);
    public static final RegistryObject<Item> LANDMARK_FIRSTIA = blockItem("landmark_firstia", SLFBlocks.LANDMARK_FIRSTIA);
    public static final RegistryObject<Item> LANDMARK_SECONDIL = blockItem("landmark_secondil", SLFBlocks.LANDMARK_SECONDIL);
    public static final RegistryObject<Item> LANDMARK_THIRDREMA = blockItem("landmark_thirdrema", SLFBlocks.LANDMARK_THIRDREMA);
    public static final RegistryObject<Item> LANDMARK_RABITUZA = blockItem("landmark_rabituza", SLFBlocks.LANDMARK_RABITUZA);
    public static final RegistryObject<Item> LANDMARK_GRAVEYARD = blockItem("landmark_graveyard", SLFBlocks.LANDMARK_GRAVEYARD);

    private static RegistryObject<Item> blockItem(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private record SimpleTier(int level, int uses, float speed, float bonus, int enchant) implements Tier {
        public int getUses() { return uses; }
        public float getSpeed() { return speed; }
        public float getAttackDamageBonus() { return bonus; }
        public int getLevel() { return level; }
        public int getEnchantmentValue() { return enchant; }
        public Ingredient getRepairIngredient() { return Ingredient.of(VORPAL_SHARD.get()); }
    }

    private record SimpleArmor(String name, int mult, int[] prot, int enchant, float tough) implements ArmorMaterial {
        private static final int[] BASE_DUR = {13, 15, 16, 11};
        public int getDurabilityForType(ArmorItem.Type type) { return BASE_DUR[type.getSlot().getIndex()] * mult; }
        public int getDefenseForType(ArmorItem.Type type) { return prot[type.getSlot().getIndex()]; }
        public int getEnchantmentValue() { return enchant; }
        public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        public Ingredient getRepairIngredient() { return Ingredient.of(VORPAL_SHARD.get()); }
        public String getName() { return name; }
        public float getToughness() { return tough; }
        public float getKnockbackResistance() { return tough >= 3.0f ? 0.1f : 0.0f; }
    }

    private SLFItems() {}
}
