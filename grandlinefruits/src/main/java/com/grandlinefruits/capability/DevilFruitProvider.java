package com.grandlinefruits.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DevilFruitProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    public static final Capability<DevilFruitData> DEVIL_FRUIT_CAP =
            CapabilityManager.get(new CapabilityToken<>() {});

    private final DevilFruitData data = new DevilFruitData();
    private final LazyOptional<DevilFruitData> optional = LazyOptional.of(() -> data);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == DEVIL_FRUIT_CAP) {
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return data.saveNbt();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        data.loadNbt(nbt);
    }

    public void invalidate() {
        optional.invalidate();
    }
}
