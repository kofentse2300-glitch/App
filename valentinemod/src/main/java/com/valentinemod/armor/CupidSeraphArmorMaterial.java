package com.valentinemod.armor;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

public enum CupidSeraphArmorMaterial implements ArmorMaterial {
    INSTANCE;

    private static final int[] BASE_DURABILITY = {13, 15, 16, 11};
    private static final int[] PROTECTION = {3, 6, 8, 3};

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return BASE_DURABILITY[type.getSlot().getIndex()] * 34;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return PROTECTION[type.getSlot().getIndex()];
    }

    @Override
    public int getEnchantmentValue() {
        return 22;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GOLD;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(ModItems.ROSE_QUARTZ.get());
    }

    @Override
    public String getName() {
        return ValentineConstants.MOD_ID + ":cupid_seraph";
    }

    @Override
    public float getToughness() {
        return 2.5f;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.08f;
    }
}
