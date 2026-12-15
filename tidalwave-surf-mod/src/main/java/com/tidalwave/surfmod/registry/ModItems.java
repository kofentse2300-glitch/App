package com.tidalwave.surfmod.registry;

import com.tidalwave.surfmod.TidalWaveMod;
import com.tidalwave.surfmod.item.SurfboardItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TidalWaveMod.MOD_ID);

    public static final RegistryObject<Item> SURFBOARD = ITEMS.register("surfboard",
            () -> new SurfboardItem(SurfboardItem.BoardVariant.CLASSIC,
                    new Item.Properties().stacksTo(1).rarity(Rarity.COMMON)));

    public static final RegistryObject<Item> PRO_SHORTBOARD = ITEMS.register("pro_shortboard",
            () -> new SurfboardItem(SurfboardItem.BoardVariant.PRO_SHORTBOARD,
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> BIZARRE_SURFBOARD = ITEMS.register("bizarre_surfboard",
            () -> new SurfboardItem(SurfboardItem.BoardVariant.BIZARRE,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private ModItems() {}
}
