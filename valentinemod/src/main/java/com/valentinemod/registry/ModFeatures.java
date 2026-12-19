package com.valentinemod.registry;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.worldgen.RomanticGazeboFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> REGISTER =
            DeferredRegister.create(Registries.FEATURE, ValentineConstants.MOD_ID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ROMANTIC_GAZEBO =
            REGISTER.register("romantic_gazebo", () -> new RomanticGazeboFeature(NoneFeatureConfiguration.CODEC));

    private ModFeatures() {}
}
