package com.manhuntmod;

import com.manhuntmod.item.AmmoMagazineItem;
import com.manhuntmod.item.HunterCompassItem;
import com.manhuntmod.item.MachineGunItem;
import com.manhuntmod.item.ManhuntBookItem;
import com.manhuntmod.item.ManhuntButtonItem;
import com.manhuntmod.item.RiotShieldItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ManhuntMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ManhuntMod.MODID);

    public static final RegistryObject<Item> MACHINE_GUN = ITEMS.register("machine_gun",
            () -> new MachineGunItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> AMMO_MAGAZINE = ITEMS.register("ammo_magazine",
            () -> new AmmoMagazineItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> RIOT_SHIELD = ITEMS.register("riot_shield",
            () -> new RiotShieldItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> HUNTER_COMPASS = ITEMS.register("hunter_compass",
            () -> new HunterCompassItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> TACTICAL_MANUAL = ITEMS.register("tactical_manual",
            () -> new ManhuntBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> MANHUNT_BUTTON = ITEMS.register("manhunt_button",
            () -> new ManhuntButtonItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.manhuntprotocol"))
                    .icon(() -> new ItemStack(MACHINE_GUN.get()))
                    .displayItems((params, out) -> {
                        out.accept(MANHUNT_BUTTON.get());
                        out.accept(HUNTER_COMPASS.get());
                        out.accept(TACTICAL_MANUAL.get());
                        out.accept(MACHINE_GUN.get());
                        out.accept(AMMO_MAGAZINE.get());
                        out.accept(RIOT_SHIELD.get());
                    })
                    .build());
}
