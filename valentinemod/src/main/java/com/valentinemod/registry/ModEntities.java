package com.valentinemod.registry;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.entity.HeartArrowEntity;
import com.valentinemod.entity.ThrownLovePotionEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> REGISTER =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ValentineConstants.MOD_ID);

    public static final RegistryObject<EntityType<HeartArrowEntity>> HEART_ARROW = REGISTER.register("heart_arrow",
            () -> EntityType.Builder.<HeartArrowEntity>of(HeartArrowEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .build("heart_arrow"));

    public static final RegistryObject<EntityType<ThrownLovePotionEntity>> THROWN_LOVE_POTION =
            REGISTER.register("thrown_love_potion",
                    () -> EntityType.Builder.<ThrownLovePotionEntity>of(ThrownLovePotionEntity::new, MobCategory.MISC)
                            .sized(0.25f, 0.25f)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build("thrown_love_potion"));

    private ModEntities() {}
}
