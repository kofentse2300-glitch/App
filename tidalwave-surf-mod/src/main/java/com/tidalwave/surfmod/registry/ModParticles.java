package com.tidalwave.surfmod.registry;

import com.tidalwave.surfmod.TidalWaveMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, TidalWaveMod.MOD_ID);

    public static final RegistryObject<SimpleParticleType> WAVE_FOAM =
            PARTICLES.register("wave_foam", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> BIZARRE_RIPPLE =
            PARTICLES.register("bizarre_ripple", () -> new SimpleParticleType(true));

    private ModParticles() {}
}
