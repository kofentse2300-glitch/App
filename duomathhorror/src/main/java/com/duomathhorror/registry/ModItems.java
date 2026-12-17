package com.duomathhorror.registry;

import com.duomathhorror.DuoMathHorrorMod;
import com.duomathhorror.item.PhaseGrimoireItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DuoMathHorrorMod.MODID);

    public static final RegistryObject<Item> PHASE_GRIMOIRE = ITEMS.register("phase_grimoire",
            () -> new PhaseGrimoireItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> STREAK_EMERALD_FEATHER = ITEMS.register("streak_emerald_feather",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> PENITENT_OWL_CROWN = ITEMS.register("penitent_owl_crown",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> DUOLINGO_SPAWN_EGG = ITEMS.register("duolingo_bird_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.DUOLINGO_BIRD, 0x58CC02, 0x162908, new Item.Properties()));
}
