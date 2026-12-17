package com.portalgun.registry;

import com.portalgun.PortalGunMod;
import com.portalgun.item.PortalGunItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, PortalGunMod.MOD_ID);

    public static final RegistryObject<PortalGunItem> PORTAL_GUN =
        ITEMS.register("portal_gun", PortalGunItem::new);

    private ModItems() {}
}
