package com.webslinger.item;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public enum SpiderSuitMaterial implements ArmorMaterial {
    SPIDER_SUIT;

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 13 * 20;
            case CHESTPLATE -> 15 * 20;
            case LEGGINGS -> 16 * 20;
            case BOOTS -> 11 * 20;
        };
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return switch (type) {
            case HELMET, BOOTS -> 1;
            case CHESTPLATE -> 3;
            case LEGGINGS -> 2;
        };
    }

    @Override public int getEnchantmentValue() { return 18; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.RED_WOOL, Items.BLUE_WOOL); }
    @Override public String getName() { return "webslinger:spider_suit"; }
    @Override public float getToughness() { return 0.0F; }
    @Override public float getKnockbackResistance() { return 0.0F; }
}
