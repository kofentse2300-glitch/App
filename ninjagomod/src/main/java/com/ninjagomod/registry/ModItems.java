package com.ninjagomod.registry;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.item.BookOfSpinjitzuItem;
import com.ninjagomod.item.GoldenWeaponItem;
import com.ninjagomod.item.NinjagoArmorItem;
import com.ninjagomod.item.RealmKeyItem;
import com.ninjagomod.world.NinjagoDimensions;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, NinjagoMod.MOD_ID);

    // Book of Spinjitzu (Element Picker, Skill Tree, Four-Arms & Merge Forge, Quest Log)
    public static final RegistryObject<Item> BOOK_OF_SPINJITZU = ITEMS.register("book_of_spinjitzu",
            () -> new BookOfSpinjitzuItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    // 4 Golden Weapons + Merged Golden Mega-Weapon + Garmadon's Dark Mega-Weapon
    public static final RegistryObject<Item> SWORD_OF_FIRE = ITEMS.register("sword_of_fire",
            () -> new GoldenWeaponItem("sword_of_fire", NinjagoElement.FIRE, 10.0F, false, false,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> NUNCHUCKS_OF_LIGHTNING = ITEMS.register("nunchucks_of_lightning",
            () -> new GoldenWeaponItem("nunchucks_of_lightning", NinjagoElement.LIGHTNING, 9.0F, false, false,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> SCYTHE_OF_QUAKES = ITEMS.register("scythe_of_quakes",
            () -> new GoldenWeaponItem("scythe_of_quakes", NinjagoElement.EARTH, 11.5F, false, false,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> SHURIKENS_OF_ICE = ITEMS.register("shurikens_of_ice",
            () -> new GoldenWeaponItem("shurikens_of_ice", NinjagoElement.ICE, 8.5F, false, false,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> GOLDEN_MEGA_WEAPON = ITEMS.register("golden_mega_weapon",
            () -> new GoldenWeaponItem("golden_mega_weapon", NinjagoElement.GOLDEN, 16.0F, true, false,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> DARK_MEGA_WEAPON = ITEMS.register("dark_mega_weapon",
            () -> new GoldenWeaponItem("dark_mega_weapon", NinjagoElement.NONE, 17.0F, true, true,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // Realm Keys for exploratory dimensions
    public static final RegistryObject<Item> UNDERWORLD_KEY = ITEMS.register("underworld_key",
            () -> new RealmKeyItem(NinjagoDimensions.UNDERWORLD, "The Underworld", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> NEVER_REALM_KEY = ITEMS.register("never_realm_key",
            () -> new RealmKeyItem(NinjagoDimensions.NEVER_REALM, "The Never-Realm", new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> DARK_ISLAND_KEY = ITEMS.register("dark_island_key",
            () -> new RealmKeyItem(NinjagoDimensions.DARK_ISLAND, "The Dark Island", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> NINJAGO_RETURN_SCROLL = ITEMS.register("ninjago_return_scroll",
            () -> new RealmKeyItem(NinjagoDimensions.OVERWORLD, "Ninjago City / Monastery", new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // Armor Sets (5 complete sets = 20 pieces, 3D GeckoLib animated)
    public static final RegistryObject<Item> FIRE_GI_HELMET = registerArmor("fire_gi_helmet", ModArmorMaterials.FIRE_GI, NinjagoElement.FIRE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> FIRE_GI_CHESTPLATE = registerArmor("fire_gi_chestplate", ModArmorMaterials.FIRE_GI, NinjagoElement.FIRE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> FIRE_GI_LEGGINGS = registerArmor("fire_gi_leggings", ModArmorMaterials.FIRE_GI, NinjagoElement.FIRE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> FIRE_GI_BOOTS = registerArmor("fire_gi_boots", ModArmorMaterials.FIRE_GI, NinjagoElement.FIRE, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> LIGHTNING_GI_HELMET = registerArmor("lightning_gi_helmet", ModArmorMaterials.LIGHTNING_GI, NinjagoElement.LIGHTNING, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> LIGHTNING_GI_CHESTPLATE = registerArmor("lightning_gi_chestplate", ModArmorMaterials.LIGHTNING_GI, NinjagoElement.LIGHTNING, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> LIGHTNING_GI_LEGGINGS = registerArmor("lightning_gi_leggings", ModArmorMaterials.LIGHTNING_GI, NinjagoElement.LIGHTNING, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> LIGHTNING_GI_BOOTS = registerArmor("lightning_gi_boots", ModArmorMaterials.LIGHTNING_GI, NinjagoElement.LIGHTNING, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> EARTH_GI_HELMET = registerArmor("earth_gi_helmet", ModArmorMaterials.EARTH_GI, NinjagoElement.EARTH, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> EARTH_GI_CHESTPLATE = registerArmor("earth_gi_chestplate", ModArmorMaterials.EARTH_GI, NinjagoElement.EARTH, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> EARTH_GI_LEGGINGS = registerArmor("earth_gi_leggings", ModArmorMaterials.EARTH_GI, NinjagoElement.EARTH, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> EARTH_GI_BOOTS = registerArmor("earth_gi_boots", ModArmorMaterials.EARTH_GI, NinjagoElement.EARTH, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> ICE_GI_HELMET = registerArmor("ice_gi_helmet", ModArmorMaterials.ICE_GI, NinjagoElement.ICE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> ICE_GI_CHESTPLATE = registerArmor("ice_gi_chestplate", ModArmorMaterials.ICE_GI, NinjagoElement.ICE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> ICE_GI_LEGGINGS = registerArmor("ice_gi_leggings", ModArmorMaterials.ICE_GI, NinjagoElement.ICE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> ICE_GI_BOOTS = registerArmor("ice_gi_boots", ModArmorMaterials.ICE_GI, NinjagoElement.ICE, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> GOLDEN_MASTER_HELMET = registerArmor("golden_master_helmet", ModArmorMaterials.GOLDEN_MASTER_GI, NinjagoElement.GOLDEN, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> GOLDEN_MASTER_CHESTPLATE = registerArmor("golden_master_chestplate", ModArmorMaterials.GOLDEN_MASTER_GI, NinjagoElement.GOLDEN, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> GOLDEN_MASTER_LEGGINGS = registerArmor("golden_master_leggings", ModArmorMaterials.GOLDEN_MASTER_GI, NinjagoElement.GOLDEN, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> GOLDEN_MASTER_BOOTS = registerArmor("golden_master_boots", ModArmorMaterials.GOLDEN_MASTER_GI, NinjagoElement.GOLDEN, ArmorItem.Type.BOOTS);

    // Block items
    public static final RegistryObject<Item> PAGODA_ROOF_TILE_ITEM = ITEMS.register("pagoda_roof_tile",
            () -> new BlockItem(ModBlocks.PAGODA_ROOF_TILE.get(), new Item.Properties()));
    public static final RegistryObject<Item> JADE_TEMPLE_STONE_ITEM = ITEMS.register("jade_temple_stone",
            () -> new BlockItem(ModBlocks.JADE_TEMPLE_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> NINJAGO_LANTERN_ITEM = ITEMS.register("ninjago_lantern",
            () -> new BlockItem(ModBlocks.NINJAGO_LANTERN.get(), new Item.Properties()));
    public static final RegistryObject<Item> DARK_ISLAND_STONE_ITEM = ITEMS.register("dark_island_stone",
            () -> new BlockItem(ModBlocks.DARK_ISLAND_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> REALM_GATE_FRAME_ITEM = ITEMS.register("realm_gate_frame",
            () -> new BlockItem(ModBlocks.REALM_GATE_FRAME.get(), new Item.Properties()));

    // Spawn Eggs
    public static final RegistryObject<Item> LEGO_NPC_SPAWN_EGG = ITEMS.register("lego_npc_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.LEGO_NPC, 0xFACC15, 0xDC2626, new Item.Properties()));
    public static final RegistryObject<Item> GARMADON_SPAWN_EGG = ITEMS.register("garmadon_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.LORD_GARMADON, 0x1E1B4B, 0x9333EA, new Item.Properties()));

    private static RegistryObject<Item> registerArmor(String name, ModArmorMaterials mat, NinjagoElement elem, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new NinjagoArmorItem(mat, type, elem, new Item.Properties().stacksTo(1).fireResistant()));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    private ModItems() {}
}
