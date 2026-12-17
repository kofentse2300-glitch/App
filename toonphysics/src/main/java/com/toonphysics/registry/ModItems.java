package com.toonphysics.registry;

import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.item.GiantMalletItem;
import com.toonphysics.item.InkBrushItem;
import com.toonphysics.item.StudioWrenchItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ToonPhysicsMod.MOD_ID);

    public static final RegistryObject<Item> GIANT_MALLET = ITEMS.register("giant_mallet",
            () -> new GiantMalletItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> INK_BRUSH = ITEMS.register("ink_brush",
            () -> new InkBrushItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> STUDIO_WRENCH = ITEMS.register("studio_wrench",
            () -> new StudioWrenchItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> TOON_CANVAS_CHECKER_ITEM = ITEMS.register("toon_canvas_checker",
            () -> new BlockItem(ModBlocks.TOON_CANVAS_CHECKER.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOON_CANVAS_SKY_ITEM = ITEMS.register("toon_canvas_sky",
            () -> new BlockItem(ModBlocks.TOON_CANVAS_SKY.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOON_CANVAS_WALL_ITEM = ITEMS.register("toon_canvas_wall",
            () -> new BlockItem(ModBlocks.TOON_CANVAS_WALL.get(), new Item.Properties()));
    public static final RegistryObject<Item> TOON_CANVAS_TRIM_ITEM = ITEMS.register("toon_canvas_trim",
            () -> new BlockItem(ModBlocks.TOON_CANVAS_TRIM.get(), new Item.Properties()));

    private ModItems() {}
}
