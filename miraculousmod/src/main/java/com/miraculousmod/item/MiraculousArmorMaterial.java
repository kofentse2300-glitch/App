package com.miraculousmod.item;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.core.MiraculousType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

public final class MiraculousArmorMaterial implements ArmorMaterial {
    private static final int[] SLOT_DEFENSE = { 4, 7, 9, 4 }; // boots, legs, chest, head (netherite+ magical suit)
    private final MiraculousType type;

    public MiraculousArmorMaterial(MiraculousType type) {
        this.type = type;
    }

    @Override public int getDurabilityForType(ArmorItem.Type slot) { return 4096; }
    @Override public int getDefenseForType(ArmorItem.Type slot) {
        int base = SLOT_DEFENSE[slot.getSlot().getIndex()];
        if (type == MiraculousType.TURTLE) return base + 2;
        if (type == MiraculousType.DRAGON) return base + 1;
        return base;
    }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public SoundEvent getEquipSound() { return SoundEvents.AMETHYST_BLOCK_CHIME; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    @Override public String getName() { return MiraculousMod.MOD_ID + ":suit_" + type.getId(); }
    @Override public float getToughness() { return type == MiraculousType.TURTLE ? 4.5f : 3.0f; }
    @Override public float getKnockbackResistance() { return type == MiraculousType.TURTLE ? 0.25f : 0.08f; }
}
