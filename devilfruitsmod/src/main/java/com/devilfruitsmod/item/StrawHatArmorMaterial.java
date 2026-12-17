package com.devilfruitsmod.item;

import com.devilfruitsmod.DevilFruitsMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

public final class StrawHatArmorMaterial implements ArmorMaterial {
    public static final StrawHatArmorMaterial INSTANCE = new StrawHatArmorMaterial();

    @Override
    public int getDurabilityForType(ArmorItem.@NotNull Type type) {
        return 0; // Unbreakable treasure
    }

    @Override
    public int getDefenseForType(ArmorItem.@NotNull Type type) {
        return 2;
    }

    @Override
    public int getEnchantmentValue() {
        return 18;
    }

    @Override
    public @NotNull SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public @NotNull Ingredient getRepairIngredient() {
        return Ingredient.of(Items.WHEAT);
    }

    @Override
    public @NotNull String getName() {
        return DevilFruitsMod.MOD_ID + ":straw_hat";
    }

    @Override
    public float getToughness() {
        return 1.0f;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.05f;
    }
}
