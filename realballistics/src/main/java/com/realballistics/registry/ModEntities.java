package com.realballistics.registry;

import com.realballistics.RealBallistics;
import com.realballistics.physics.FallingStructureEntity;
import com.realballistics.physics.SettledDebrisEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, RealBallistics.MOD_ID);

    public static final RegistryObject<EntityType<FallingStructureEntity>> FALLING_STRUCTURE =
            ENTITIES.register("falling_structure", () ->
                    EntityType.Builder.<FallingStructureEntity>of(FallingStructureEntity::new, MobCategory.MISC)
                            .sized(1.0f, 1.0f)
                            .clientTrackingRange(96)
                            .updateInterval(1)
                            .build("falling_structure"));

    public static final RegistryObject<EntityType<SettledDebrisEntity>> SETTLED_DEBRIS =
            ENTITIES.register("settled_debris", () ->
                    EntityType.Builder.<SettledDebrisEntity>of(SettledDebrisEntity::new, MobCategory.MISC)
                            .sized(1.0f, 1.0f)
                            .clientTrackingRange(96)
                            .updateInterval(10)
                            .build("settled_debris"));
}
