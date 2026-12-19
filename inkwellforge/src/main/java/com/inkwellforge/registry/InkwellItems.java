package com.inkwellforge.registry;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.core.WeaponType;
import com.inkwellforge.item.CupWeaponItem;
import com.inkwellforge.item.InkContractKitItem;
import com.inkwellforge.item.RubberHoseCharmItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class InkwellItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, InkwellForgeMod.MOD_ID);

    public static final RegistryObject<Item> PEASHOOTER = ITEMS.register("peashooter",
            () -> new CupWeaponItem(WeaponType.PEASHOOTER, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> SPREAD_SHOT = ITEMS.register("spread_shot",
            () -> new CupWeaponItem(WeaponType.SPREAD, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> CHASER = ITEMS.register("chaser",
            () -> new CupWeaponItem(WeaponType.CHASER, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> LOBBER = ITEMS.register("lobber",
            () -> new CupWeaponItem(WeaponType.LOBBER, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> CONTRACT_KIT = ITEMS.register("contract_kit",
            () -> new InkContractKitItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> RUBBER_HOSE_CHARM = ITEMS.register("rubber_hose_charm",
            () -> new RubberHoseCharmItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> SOUL_CONTRACT = ITEMS.register("soul_contract",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> BARON_ROOT_SIGN_ITEM = ITEMS.register("baron_root_sign",
            () -> new BlockItem(InkwellBlocks.BARON_ROOT_SIGN.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> BRASS_AUTOMATON_SIGN_ITEM = ITEMS.register("brass_automaton_sign",
            () -> new BlockItem(InkwellBlocks.BRASS_AUTOMATON_SIGN.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> KING_ROLLER_SIGN_ITEM = ITEMS.register("king_roller_sign",
            () -> new BlockItem(InkwellBlocks.KING_ROLLER_SIGN.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ARENA_EXIT_SIGN_ITEM = ITEMS.register("arena_exit_sign",
            () -> new BlockItem(InkwellBlocks.ARENA_EXIT_SIGN.get(), new Item.Properties().rarity(Rarity.COMMON)));

    public static final RegistryObject<Item> STAGE_FLOOR_ITEM = ITEMS.register("stage_floor",
            () -> new BlockItem(InkwellBlocks.STAGE_FLOOR.get(), new Item.Properties()));

    public static final RegistryObject<Item> STAGE_TRIM_ITEM = ITEMS.register("stage_trim",
            () -> new BlockItem(InkwellBlocks.STAGE_TRIM.get(), new Item.Properties()));

    public static final RegistryObject<Item> STAGE_PLATFORM_ITEM = ITEMS.register("stage_platform",
            () -> new BlockItem(InkwellBlocks.STAGE_PLATFORM.get(), new Item.Properties()));

    private InkwellItems() {}
}
