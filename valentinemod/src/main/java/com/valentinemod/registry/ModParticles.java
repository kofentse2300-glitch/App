package com.valentinemod.registry;

import com.valentinemod.core.ValentineConstants;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> REGISTER =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ValentineConstants.MOD_ID);

    public static final RegistryObject<SimpleParticleType> FLOATING_HEART =
            REGISTER.register("floating_heart", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> ROSE_PETAL =
            REGISTER.register("rose_petal", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> GOLDEN_SPARKLE =
            REGISTER.register("golden_sparkle", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> HEART_RING =
            REGISTER.register("heart_ring", () -> new SimpleParticleType(true));

    private ModParticles() {}
}
