package com.grandlinefruits.registry;

import com.grandlinefruits.GrandLineFruitsMod;
import com.grandlinefruits.item.GumGumFruitItem;
import com.grandlinefruits.item.StrawHatItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, GrandLineFruitsMod.MOD_ID);

    public static final RegistryObject<Item> GUM_GUM_FRUIT = ITEMS.register("gum_gum_fruit",
            () -> new GumGumFruitItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> STRAW_HAT = ITEMS.register("straw_hat",
            () -> new StrawHatItem(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
