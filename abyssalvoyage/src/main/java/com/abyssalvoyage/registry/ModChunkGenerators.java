package com.abyssalvoyage.registry;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.worldgen.OceanWorldChunkGenerator;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModChunkGenerators {
    public static final DeferredRegister<Codec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, AbyssalVoyageMod.MODID);

    public static final RegistryObject<Codec<OceanWorldChunkGenerator>> OCEAN_WORLD =
            CHUNK_GENERATORS.register("ocean_world", () -> OceanWorldChunkGenerator.CODEC);

    private ModChunkGenerators() {}
}
