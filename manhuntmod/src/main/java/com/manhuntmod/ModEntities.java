package com.manhuntmod;

import com.manhuntmod.entity.BulletEntity;
import com.manhuntmod.entity.CarvedFallingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ManhuntMod.MODID);

    public static final RegistryObject<EntityType<BulletEntity>> BULLET = ENTITIES.register("bullet",
            () -> EntityType.Builder.<BulletEntity>of(BulletEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("bullet"));

    public static final RegistryObject<EntityType<CarvedFallingEntity>> CARVED_FALLING = ENTITIES.register("carved_falling",
            () -> EntityType.Builder.<CarvedFallingEntity>of(CarvedFallingEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(48)
                    .updateInterval(1)
                    .build("carved_falling"));
}
