package com.mythicfruits.registry;

import com.mythicfruits.MythicFruitsMod;
import com.mythicfruits.entity.AbilityEffectEntity;
import com.mythicfruits.entity.TransformationAuraEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MythicFruitsMod.MOD_ID);

    public static final RegistryObject<EntityType<AbilityEffectEntity>> ABILITY_EFFECT = ENTITIES.register("ability_effect",
            () -> EntityType.Builder.<AbilityEffectEntity>of(AbilityEffectEntity::new, MobCategory.MISC)
                    .sized(1.4f, 1.4f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("ability_effect"));

    public static final RegistryObject<EntityType<TransformationAuraEntity>> TRANSFORM_AURA = ENTITIES.register("transform_aura",
            () -> EntityType.Builder.<TransformationAuraEntity>of(TransformationAuraEntity::new, MobCategory.MISC)
                    .sized(2.0f, 3.0f)
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build("transform_aura"));
}
