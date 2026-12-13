package com.webslinger.registry;

import com.webslinger.WebSlingerMod;
import com.webslinger.item.SpiderSuitMaterial;
import com.webslinger.item.WebShootersItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    private ModItems() {}

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, WebSlingerMod.MODID);

    public static final RegistryObject<Item> WEB_SHOOTERS = ITEMS.register("web_shooters",
            () -> new WebShootersItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    /** Only exists so the thrown web ball entity has something to render. Not in the creative tab. */
    public static final RegistryObject<Item> WEB_BALL = ITEMS.register("web_ball",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> SPIDER_MASK = ITEMS.register("spider_mask",
            () -> new ArmorItem(SpiderSuitMaterial.SPIDER_SUIT, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> SPIDER_SUIT = ITEMS.register("spider_suit",
            () -> new ArmorItem(SpiderSuitMaterial.SPIDER_SUIT, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> SPIDER_PANTS = ITEMS.register("spider_pants",
            () -> new ArmorItem(SpiderSuitMaterial.SPIDER_SUIT, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> SPIDER_BOOTS = ITEMS.register("spider_boots",
            () -> new ArmorItem(SpiderSuitMaterial.SPIDER_SUIT, ArmorItem.Type.BOOTS, new Item.Properties()));
}
