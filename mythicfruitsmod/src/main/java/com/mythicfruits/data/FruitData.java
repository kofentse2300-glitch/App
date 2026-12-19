package com.mythicfruits.data;

import com.mythicfruits.core.FruitRules;
import com.mythicfruits.core.FruitType;
import net.minecraft.nbt.CompoundTag;

public class FruitData implements IFruitData {
    private FruitType fruit = FruitType.NONE;
    private int formIndex = 0;
    private float stamina = 100.0f;
    private final float maxStamina = 100.0f;
    private boolean auraActive = true;
    private final int[] cooldowns = new int[5];

    @Override public FruitType getFruit() { return fruit; }
    @Override public void setFruit(FruitType fruit) {
        this.fruit = fruit == null ? FruitType.NONE : fruit;
        this.formIndex = 0;
        this.stamina = this.maxStamina;
        for (int i = 0; i < cooldowns.length; i++) cooldowns[i] = 0;
    }
    @Override public int getFormIndex() { return formIndex; }
    @Override public void setFormIndex(int index) { this.formIndex = Math.max(0, index); }
    @Override public float getStamina() { return stamina; }
    @Override public void setStamina(float stamina) { this.stamina = Math.max(0.0f, Math.min(maxStamina, stamina)); }
    @Override public float getMaxStamina() { return maxStamina; }
    @Override public boolean isAuraActive() { return auraActive; }
    @Override public void setAuraActive(boolean active) { this.auraActive = active; }
    @Override public int getCooldown(int slot) { return (slot >= 0 && slot < cooldowns.length) ? cooldowns[slot] : 0; }
    @Override public void setCooldown(int slot, int ticks) { if (slot >= 0 && slot < cooldowns.length) cooldowns[slot] = Math.max(0, ticks); }
    @Override public int[] getCooldowns() { return cooldowns; }
    @Override public void tickAll() {
        FruitRules.tickCooldowns(cooldowns);
        this.stamina = FruitRules.regenStamina(this.stamina, this.maxStamina, 0.45f, this.formIndex > 0);
    }
    @Override public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("fruit", fruit.getId());
        tag.putInt("formIndex", formIndex);
        tag.putFloat("stamina", stamina);
        tag.putBoolean("auraActive", auraActive);
        tag.putIntArray("cooldowns", cooldowns);
        return tag;
    }
    @Override public void deserializeNBT(CompoundTag tag) {
        this.fruit = FruitType.fromId(tag.getString("fruit"));
        this.formIndex = tag.getInt("formIndex");
        this.stamina = tag.contains("stamina") ? tag.getFloat("stamina") : maxStamina;
        this.auraActive = !tag.contains("auraActive") || tag.getBoolean("auraActive");
        int[] cd = tag.getIntArray("cooldowns");
        for (int i = 0; i < cooldowns.length; i++) cooldowns[i] = i < cd.length ? cd[i] : 0;
    }
    @Override public void copyFrom(IFruitData other) {
        this.fruit = other.getFruit();
        this.formIndex = other.getFormIndex();
        this.stamina = other.getStamina();
        this.auraActive = other.isAuraActive();
        int[] src = other.getCooldowns();
        System.arraycopy(src, 0, this.cooldowns, 0, Math.min(src.length, this.cooldowns.length));
    }
}
