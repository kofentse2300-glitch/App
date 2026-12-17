package com.toonphysics.registry;

import com.toonphysics.ToonPhysicsMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ToonPhysicsMod.MOD_ID);

    public static final RegistryObject<SimpleParticleType> TOON_STAR = reg("toon_star");
    public static final RegistryObject<SimpleParticleType> TOON_POW = reg("toon_pow");
    public static final RegistryObject<SimpleParticleType> TOON_DUST = reg("toon_dust");
    public static final RegistryObject<SimpleParticleType> TOON_INK = reg("toon_ink");
    public static final RegistryObject<SimpleParticleType> TOON_SWEAT = reg("toon_sweat");
    public static final RegistryObject<SimpleParticleType> TOON_RING = reg("toon_ring");

    private static RegistryObject<SimpleParticleType> reg(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(false));
    }

    private ModParticles() {}
}
