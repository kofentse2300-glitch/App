package com.realballistics.registry;

import com.realballistics.RealBallistics;
import com.realballistics.item.AmmoItem;
import com.realballistics.item.GunItem;
import com.realballistics.item.GunType;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, RealBallistics.MOD_ID);

    public static final RegistryObject<Item> M4A1_RIFLE = ITEMS.register("m4a1_rifle",
            () -> new GunItem(GunType.M4A1, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> M9_PISTOL = ITEMS.register("m9_pistol",
            () -> new GunItem(GunType.M9A3, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> M870_SHOTGUN = ITEMS.register("m870_shotgun",
            () -> new GunItem(GunType.M870, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> RIFLE_AMMO = ITEMS.register("rifle_ammo",
            () -> new AmmoItem(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> PISTOL_AMMO = ITEMS.register("pistol_ammo",
            () -> new AmmoItem(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> SHOTGUN_SHELL = ITEMS.register("shotgun_shell",
            () -> new AmmoItem(new Item.Properties().stacksTo(64)));

    public static Item getAmmoFor(GunType type) {
        return switch (type) {
            case M4A1 -> RIFLE_AMMO.get();
            case M9A3 -> PISTOL_AMMO.get();
            case M870 -> SHOTGUN_SHELL.get();
        };
    }
}
