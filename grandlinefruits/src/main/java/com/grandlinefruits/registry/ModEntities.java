package com.grandlinefruits.registry;

import com.grandlinefruits.GrandLineFruitsMod;
import com.grandlinefruits.entity.RubberAttackEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GrandLineFruitsMod.MOD_ID);

    public static final RegistryObject<EntityType<RubberAttackEntity>> RUBBER_ATTACK =
            ENTITIES.register("rubber_attack",
                    () -> EntityType.Builder.<RubberAttackEntity>of(RubberAttackEntity::new, MobCategory.MISC)
                            .sized(1.1f, 1.1f)
                            .clientTrackingRange(24)
                            .updateInterval(1)
                            .fireImmune()
                            .build("rubber_attack"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
