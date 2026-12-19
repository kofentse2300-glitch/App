package com.tacticalarmory.registry;

import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.gun.AmmoItem;
import com.tacticalarmory.gun.GunItem;
import com.tacticalarmory.gun.GunSpec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TacticalArmoryMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TacticalArmoryMod.MOD_ID);

    public static final RegistryObject<Item> M4A1 = ITEMS.register("m4a1_rifle", () -> new GunItem(GunSpec.M4A1));
    public static final RegistryObject<Item> GLOCK19 = ITEMS.register("glock19_pistol", () -> new GunItem(GunSpec.GLOCK19));
    public static final RegistryObject<Item> REMINGTON870 = ITEMS.register("remington870_shotgun", () -> new GunItem(GunSpec.REMINGTON870));
    public static final RegistryObject<Item> M24 = ITEMS.register("m24_sniper", () -> new GunItem(GunSpec.M24));

    public static final RegistryObject<Item> AMMO_556 = ITEMS.register("ammo_556", () -> new AmmoItem("ammo_556"));
    public static final RegistryObject<Item> AMMO_9MM = ITEMS.register("ammo_9mm", () -> new AmmoItem("ammo_9mm"));
    public static final RegistryObject<Item> AMMO_12GAUGE = ITEMS.register("ammo_12gauge", () -> new AmmoItem("ammo_12gauge"));
    public static final RegistryObject<Item> AMMO_762 = ITEMS.register("ammo_762", () -> new AmmoItem("ammo_762"));

    public static final RegistryObject<CreativeModeTab> TACTICAL_TAB = CREATIVE_TABS.register("tacticalarmory", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tacticalarmory"))
                    .icon(() -> new ItemStack(M4A1.get()))
                    .displayItems((params, out) -> {
                        out.accept(M4A1.get());
                        out.accept(GLOCK19.get());
                        out.accept(REMINGTON870.get());
                        out.accept(M24.get());
                        out.accept(AMMO_556.get());
                        out.accept(AMMO_9MM.get());
                        out.accept(AMMO_12GAUGE.get());
                        out.accept(AMMO_762.get());
                    })
                    .build());

    public static Item getAmmoItem(String ammoId) {
        return switch (ammoId) {
            case "ammo_556" -> AMMO_556.get();
            case "ammo_9mm" -> AMMO_9MM.get();
            case "ammo_12gauge" -> AMMO_12GAUGE.get();
            case "ammo_762" -> AMMO_762.get();
            default -> AMMO_556.get();
        };
    }

    private ModItems() {}
}
