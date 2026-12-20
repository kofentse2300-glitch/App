package com.jujutsukaisen.capability;

import com.jujutsukaisen.JujutsuKaisenMod;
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

public class PlayerJujutsuDataProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    public static final ResourceLocation IDENTIFIER =
            new ResourceLocation(JujutsuKaisenMod.MOD_ID, "player_jujutsu_data");

    public static final Capability<PlayerJujutsuData> CAPABILITY =
            CapabilityManager.get(new CapabilityToken<>() {});

    private PlayerJujutsuData data = null;
    private final LazyOptional<PlayerJujutsuData> optional = LazyOptional.of(this::getOrCreate);

    private PlayerJujutsuData getOrCreate() {
        if (this.data == null) {
            this.data = new PlayerJujutsuData();
        }
        return this.data;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == CAPABILITY) {
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return getOrCreate().saveNBTData();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        getOrCreate().loadNBTData(nbt);
    }

    public void invalidate() {
        optional.invalidate();
    }
}
