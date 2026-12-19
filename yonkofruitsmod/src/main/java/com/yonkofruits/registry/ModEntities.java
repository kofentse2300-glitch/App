package com.yonkofruits.registry;

import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.entity.AbilityVfxEntity;
import com.yonkofruits.entity.TransformationAvatarEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, YonkoFruitsMod.MOD_ID);

    public static final RegistryObject<EntityType<AbilityVfxEntity>> ABILITY_VFX = ENTITIES.register("ability_vfx",
            () -> EntityType.Builder.of(AbilityVfxEntity::new, MobCategory.MISC)
                    .sized(1.2f, 1.2f)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .build("ability_vfx"));

    public static final RegistryObject<EntityType<TransformationAvatarEntity>> TRANSFORMATION_AVATAR = ENTITIES.register("transformation_avatar",
            () -> EntityType.Builder.of(TransformationAvatarEntity::new, MobCategory.MISC)
                    .sized(1.0f, 2.2f)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .build("transformation_avatar"));

    private ModEntities() {}
}
