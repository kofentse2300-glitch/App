package com.blockbody.menu;

import com.blockbody.BlockBodyMod;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, BlockBodyMod.MOD_ID);

    public static final RegistryObject<MenuType<BodyBuilderMenu>> BODY_BUILDER =
            MENUS.register("body_builder", () -> IForgeMenuType.create((windowId, inv, buf) -> new BodyBuilderMenu(windowId, inv)));

    private ModMenus() {}
}
