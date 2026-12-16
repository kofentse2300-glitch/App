package com.spatialmod;

import com.spatialmod.entity.SeveredChunkEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SpatialMod.MODID);

    public static final RegistryObject<EntityType<SeveredChunkEntity>> CHUNK = ENTITIES.register("severed_chunk",
            () -> EntityType.Builder.<SeveredChunkEntity>of(SeveredChunkEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .fireImmune()
                    .build("severed_chunk"));
}
