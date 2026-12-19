package com.mythicfruits.data;

import com.mythicfruits.core.FruitType;
import net.minecraft.nbt.CompoundTag;

public interface IFruitData {
    FruitType getFruit();
    void setFruit(FruitType fruit);
    int getFormIndex();
    void setFormIndex(int index);
    float getStamina();
    void setStamina(float stamina);
    float getMaxStamina();
    boolean isAuraActive();
    void setAuraActive(boolean active);
    int getCooldown(int slot);
    void setCooldown(int slot, int ticks);
    int[] getCooldowns();
    void tickAll();
    CompoundTag serializeNBT();
    void deserializeNBT(CompoundTag tag);
    void copyFrom(IFruitData other);
}
