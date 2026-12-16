package com.ninjagomod.registry;

import com.ninjagomod.NinjagoMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, NinjagoMod.MOD_ID);

    public static final RegistryObject<SimpleParticleType> FIRE_SPIN =
            PARTICLES.register("fire_spin", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> LIGHTNING_ARC =
            PARTICLES.register("lightning_arc", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> EARTH_SHARD =
            PARTICLES.register("earth_shard", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> ICE_CRYSTAL =
            PARTICLES.register("ice_crystal", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> GOLDEN_ENERGY =
            PARTICLES.register("golden_energy", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> DARKNESS_RIFT =
            PARTICLES.register("darkness_rift", () -> new SimpleParticleType(true));

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }

    private ModParticles() {}
}
