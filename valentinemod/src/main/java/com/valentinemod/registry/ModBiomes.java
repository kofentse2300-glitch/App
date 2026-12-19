package com.valentinemod.registry;

import com.valentinemod.core.ValentineConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

public final class ModBiomes {
    public static final ResourceKey<Biome> ROSEPETAL_SANCTUARY = ResourceKey.create(
            Registries.BIOME,
            new ResourceLocation(ValentineConstants.MOD_ID, "rosepetal_sanctuary")
    );

    private ModBiomes() {}
}
