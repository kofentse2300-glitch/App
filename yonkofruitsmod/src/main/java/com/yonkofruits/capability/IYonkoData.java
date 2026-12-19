package com.yonkofruits.capability;

import com.yonkofruits.core.YonkoState;
import net.minecraft.nbt.CompoundTag;

public interface IYonkoData {
    YonkoState state();
    CompoundTag saveNbt();
    void loadNbt(CompoundTag tag);
}
