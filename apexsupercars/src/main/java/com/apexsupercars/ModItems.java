package com.apexsupercars;

import com.apexsupercars.entity.SupercarVariant;
import com.apexsupercars.item.CarWrenchItem;
import com.apexsupercars.item.FuelCanItem;
import com.apexsupercars.item.RepairKitItem;
import com.apexsupercars.item.SupercarItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ApexSupercarsMod.MODID);

    public static final RegistryObject<Item> SUPERCAR_CRIMSON = ITEMS.register("supercar_crimson",
            () -> new SupercarItem(SupercarVariant.CRIMSON, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SUPERCAR_OBSIDIAN = ITEMS.register("supercar_obsidian",
            () -> new SupercarItem(SupercarVariant.OBSIDIAN, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SUPERCAR_COBALT = ITEMS.register("supercar_cobalt",
            () -> new SupercarItem(SupercarVariant.COBALT, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> FUEL_CAN = ITEMS.register("fuel_can",
            () -> new FuelCanItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> REPAIR_KIT = ITEMS.register("repair_kit",
            () -> new RepairKitItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> CAR_WRENCH = ITEMS.register("car_wrench",
            () -> new CarWrenchItem(new Item.Properties().stacksTo(1)));
}
