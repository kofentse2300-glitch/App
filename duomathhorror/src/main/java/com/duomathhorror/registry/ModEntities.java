package com.duomathhorror.registry;

import com.duomathhorror.DuoMathHorrorMod;
import com.duomathhorror.entity.DuolingoBirdEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DuoMathHorrorMod.MODID);

    public static final RegistryObject<EntityType<DuolingoBirdEntity>> DUOLINGO_BIRD =
            ENTITIES.register("duolingo_bird", () ->
                    EntityType.Builder.of(DuolingoBirdEntity::new, MobCategory.MONSTER)
                            .sized(0.95f, 1.95f)
                            .clientTrackingRange(10)
                            .build("duolingo_bird"));
}
