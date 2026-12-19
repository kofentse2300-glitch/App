package com.yonkofruits.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class YonkoDataProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    public static final ResourceLocation ID = new ResourceLocation("yonkofruits", "player_data");
    public static final Capability<IYonkoData> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    private final YonkoDataImpl data = new YonkoDataImpl();
    private final LazyOptional<IYonkoData> optional = LazyOptional.of(() -> data);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return CAPABILITY.orEmpty(cap, optional);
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
