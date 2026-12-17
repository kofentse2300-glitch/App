package com.devilfruitsmod.registry;

import com.devilfruitsmod.DevilFruitsMod;
import com.devilfruitsmod.item.GumGumFruitItem;
import com.devilfruitsmod.item.StrawHatItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DevilFruitsMod.MOD_ID);

    public static final RegistryObject<GumGumFruitItem> GUM_GUM_FRUIT =
            ITEMS.register("gum_gum_fruit", GumGumFruitItem::new);

    public static final RegistryObject<StrawHatItem> STRAW_HAT =
            ITEMS.register("straw_hat", StrawHatItem::new);

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    private ModItems() {}
}
