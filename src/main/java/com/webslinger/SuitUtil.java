package com.webslinger;

import com.webslinger.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class SuitUtil {
    private SuitUtil() {}

    /** The suit's chest piece has the wrist shooters built in. */
    public static boolean wearingSuit(Player p) {
        return p.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SPIDER_SUIT.get());
    }

    public static boolean wearingFullSuit(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SPIDER_MASK.get())
                && wearingSuit(p)
                && p.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SPIDER_PANTS.get())
                && p.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SPIDER_BOOTS.get());
    }

    public static boolean hasShooters(Player p) {
        for (ItemStack s : p.getInventory().items) {
            if (s.is(ModItems.WEB_SHOOTERS.get())) return true;
        }
        for (ItemStack s : p.getInventory().offhand) {
            if (s.is(ModItems.WEB_SHOOTERS.get())) return true;
        }
        return false;
    }

    /** Web abilities need the suit (built-in shooters) or standalone Web Shooters in the inventory. */
    public static boolean canSling(Player p) {
        return wearingSuit(p) || hasShooters(p);
    }
}
