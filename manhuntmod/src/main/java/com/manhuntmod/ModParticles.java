package com.manhuntmod;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ManhuntMod.MODID);

    public static final RegistryObject<SimpleParticleType> BULLET_SPARK =
            PARTICLES.register("bullet_spark", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> SHOCKWAVE_RING =
            PARTICLES.register("shockwave_ring", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DEBRIS_CHIP =
            PARTICLES.register("debris_chip", () -> new SimpleParticleType(true));
}
