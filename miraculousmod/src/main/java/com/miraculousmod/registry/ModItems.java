package com.miraculousmod.registry;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.item.MiracleBoxItem;
import com.miraculousmod.item.MiraculousJewelItem;
import com.miraculousmod.item.MiraculousSuitItem;
import com.miraculousmod.item.MiraculousWeaponItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MiraculousMod.MOD_ID);

    public static final RegistryObject<Item> MIRACLE_BOX = ITEMS.register("miracle_box", MiracleBoxItem::new);

    public static final Map<MiraculousType, RegistryObject<MiraculousJewelItem>> JEWELS = new EnumMap<>(MiraculousType.class);
    public static final Map<MiraculousType, RegistryObject<MiraculousWeaponItem>> WEAPONS = new EnumMap<>(MiraculousType.class);
    public static final Map<MiraculousType, RegistryObject<MiraculousSuitItem>> HELMETS = new EnumMap<>(MiraculousType.class);
    public static final Map<MiraculousType, RegistryObject<MiraculousSuitItem>> CHESTPLATES = new EnumMap<>(MiraculousType.class);
    public static final Map<MiraculousType, RegistryObject<MiraculousSuitItem>> LEGGINGS = new EnumMap<>(MiraculousType.class);
    public static final Map<MiraculousType, RegistryObject<MiraculousSuitItem>> BOOTS = new EnumMap<>(MiraculousType.class);

    static {
        for (MiraculousType type : MiraculousType.values()) {
            String id = type.getId();
            JEWELS.put(type, ITEMS.register("miraculous_" + id, () -> new MiraculousJewelItem(type)));
            WEAPONS.put(type, ITEMS.register("weapon_" + id, () -> new MiraculousWeaponItem(type)));
            HELMETS.put(type, ITEMS.register("suit_" + id + "_helmet", () -> new MiraculousSuitItem(type, ArmorItem.Type.HELMET)));
            CHESTPLATES.put(type, ITEMS.register("suit_" + id + "_chestplate", () -> new MiraculousSuitItem(type, ArmorItem.Type.CHESTPLATE)));
            LEGGINGS.put(type, ITEMS.register("suit_" + id + "_leggings", () -> new MiraculousSuitItem(type, ArmorItem.Type.LEGGINGS)));
            BOOTS.put(type, ITEMS.register("suit_" + id + "_boots", () -> new MiraculousSuitItem(type, ArmorItem.Type.BOOTS)));
        }
    }

    public static MiraculousSuitItem getSuitPiece(MiraculousType type, EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> HELMETS.get(type).get();
            case CHEST -> CHESTPLATES.get(type).get();
            case LEGS -> LEGGINGS.get(type).get();
            case FEET -> BOOTS.get(type).get();
            default -> CHESTPLATES.get(type).get();
        };
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
