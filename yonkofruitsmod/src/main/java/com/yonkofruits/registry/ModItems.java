package com.yonkofruits.registry;

import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.item.DevilFruitItem;
import com.yonkofruits.item.SeaPrismResetItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, YonkoFruitsMod.MOD_ID);

    public static final RegistryObject<Item> GUM_NIKA_FRUIT = ITEMS.register("gum_nika_fruit",
            () -> new DevilFruitItem(FruitType.GUM_NIKA));
    public static final RegistryObject<Item> DRAGON_FRUIT = ITEMS.register("dragon_fruit",
            () -> new DevilFruitItem(FruitType.DRAGON));
    public static final RegistryObject<Item> MAGNET_FRUIT = ITEMS.register("magnet_fruit",
            () -> new DevilFruitItem(FruitType.MAGNET));
    public static final RegistryObject<Item> PHOENIX_FRUIT = ITEMS.register("phoenix_fruit",
            () -> new DevilFruitItem(FruitType.PHOENIX));
    public static final RegistryObject<Item> SEA_PRISM_SHARD = ITEMS.register("sea_prism_shard",
            SeaPrismResetItem::new);

    private ModItems() {}
}
