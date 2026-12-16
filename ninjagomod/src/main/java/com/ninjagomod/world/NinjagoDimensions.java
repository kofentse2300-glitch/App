package com.ninjagomod.world;

import com.ninjagomod.NinjagoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class NinjagoDimensions {
    public static final ResourceKey<Level> OVERWORLD = Level.OVERWORLD;

    public static final ResourceKey<Level> UNDERWORLD = ResourceKey.create(
            Registries.DIMENSION, new ResourceLocation(NinjagoMod.MOD_ID, "underworld"));

    public static final ResourceKey<Level> NEVER_REALM = ResourceKey.create(
            Registries.DIMENSION, new ResourceLocation(NinjagoMod.MOD_ID, "never_realm"));

    public static final ResourceKey<Level> DARK_ISLAND = ResourceKey.create(
            Registries.DIMENSION, new ResourceLocation(NinjagoMod.MOD_ID, "dark_island"));

    private NinjagoDimensions() {}
}
