package com.tidalwave.surfmod.registry;

import com.tidalwave.surfmod.TidalWaveMod;
import com.tidalwave.surfmod.entity.BizarreSurfboardEntity;
import com.tidalwave.surfmod.entity.SurfboardEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, TidalWaveMod.MOD_ID);

    public static final RegistryObject<EntityType<SurfboardEntity>> SURFBOARD =
            ENTITY_TYPES.register("surfboard",
                    () -> EntityType.Builder.<SurfboardEntity>of(SurfboardEntity::new, MobCategory.MISC)
                            .sized(1.35f, 0.45f)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build(new ResourceLocation(TidalWaveMod.MOD_ID, "surfboard").toString()));

    public static final RegistryObject<EntityType<BizarreSurfboardEntity>> BIZARRE_SURFBOARD =
            ENTITY_TYPES.register("bizarre_surfboard",
                    () -> EntityType.Builder.<BizarreSurfboardEntity>of(BizarreSurfboardEntity::new, MobCategory.MISC)
                            .sized(1.45f, 0.5f)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build(new ResourceLocation(TidalWaveMod.MOD_ID, "bizarre_surfboard").toString()));

    private ModEntities() {}
}
