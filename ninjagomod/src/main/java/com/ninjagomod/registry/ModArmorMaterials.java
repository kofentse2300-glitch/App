package com.ninjagomod.registry;

import com.ninjagomod.NinjagoMod;
import net.minecraft.Util;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.function.Supplier;

public enum ModArmorMaterials implements ArmorMaterial {
    FIRE_GI("fire_gi", 32, makeDefense(3, 6, 8, 3), 18, SoundEvents.ARMOR_EQUIP_GOLD, 2.0F, 0.05F, () -> Ingredient.of(Items.GOLD_INGOT)),
    LIGHTNING_GI("lightning_gi", 32, makeDefense(3, 6, 8, 3), 18, SoundEvents.ARMOR_EQUIP_GOLD, 2.0F, 0.05F, () -> Ingredient.of(Items.GOLD_INGOT)),
    EARTH_GI("earth_gi", 36, makeDefense(4, 7, 8, 3), 16, SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.15F, () -> Ingredient.of(Items.GOLD_INGOT)),
    ICE_GI("ice_gi", 32, makeDefense(3, 6, 8, 3), 18, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F, 0.05F, () -> Ingredient.of(Items.GOLD_INGOT)),
    GOLDEN_MASTER_GI("golden_master_gi", 45, makeDefense(4, 7, 9, 4), 25, SoundEvents.ARMOR_EQUIP_NETHERITE, 4.0F, 0.20F, () -> Ingredient.of(Items.NETHERITE_INGOT));

    private static final EnumMap<ArmorItem.Type, Integer> HEALTH_FUNCTION_FOR_TYPE = Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
        map.put(ArmorItem.Type.BOOTS, 13);
        map.put(ArmorItem.Type.LEGGINGS, 15);
        map.put(ArmorItem.Type.CHESTPLATE, 16);
        map.put(ArmorItem.Type.HELMET, 11);
    });

    private static EnumMap<ArmorItem.Type, Integer> makeDefense(int boots, int legs, int chest, int helmet) {
        EnumMap<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
        map.put(ArmorItem.Type.BOOTS, boots);
        map.put(ArmorItem.Type.LEGGINGS, legs);
        map.put(ArmorItem.Type.CHESTPLATE, chest);
        map.put(ArmorItem.Type.HELMET, helmet);
        return map;
    }

    private final String name;
    private final int durabilityMultiplier;
    private final EnumMap<ArmorItem.Type, Integer> protectionFunctionForType;
    private final int enchantmentValue;
    private final SoundEvent sound;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<Ingredient> repairIngredient;

    ModArmorMaterials(String name, int durabilityMultiplier, EnumMap<ArmorItem.Type, Integer> protection,
                      int enchantmentValue, SoundEvent sound, float toughness, float knockbackResistance,
                      Supplier<Ingredient> repairIngredient) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.protectionFunctionForType = protection;
        this.enchantmentValue = enchantmentValue;
        this.sound = sound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairIngredient = repairIngredient;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return HEALTH_FUNCTION_FOR_TYPE.get(type) * this.durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return this.protectionFunctionForType.get(type);
    }

    @Override
    public int getEnchantmentValue() {
        return this.enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return this.sound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return this.repairIngredient.get();
    }

    @Override
    public String getName() {
        return NinjagoMod.MOD_ID + ":" + this.name;
    }

    @Override
    public float getToughness() {
        return this.toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return this.knockbackResistance;
    }
}
