package com.toonphysics.registry;

import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.entity.DoodleCreatureEntity;
import com.toonphysics.entity.DoodlePropEntity;
import com.toonphysics.entity.PaintedPortalEntity;
import com.toonphysics.entity.RugPullBlockEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ToonPhysicsMod.MOD_ID);

    public static final RegistryObject<EntityType<RugPullBlockEntity>> RUG_PULL_BLOCK =
            ENTITIES.register("rug_pull_block", () -> EntityType.Builder.<RugPullBlockEntity>of(
                    RugPullBlockEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("rug_pull_block"));

    public static final RegistryObject<EntityType<PaintedPortalEntity>> PAINTED_PORTAL =
            ENTITIES.register("painted_portal", () -> EntityType.Builder.<PaintedPortalEntity>of(
                    PaintedPortalEntity::new, MobCategory.MISC)
                    .sized(0.5F, 2.0F)
                    .clientTrackingRange(12)
                    .updateInterval(5)
                    .fireImmune()
                    .build("painted_portal"));

    public static final RegistryObject<EntityType<DoodleCreatureEntity>> DOODLE_CREATURE =
            ENTITIES.register("doodle_creature", () -> EntityType.Builder.<DoodleCreatureEntity>of(
                    DoodleCreatureEntity::new, MobCategory.CREATURE)
                    .sized(0.85F, 1.35F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build("doodle_creature"));

    public static final RegistryObject<EntityType<DoodlePropEntity>> DOODLE_PROP =
            ENTITIES.register("doodle_prop", () -> EntityType.Builder.<DoodlePropEntity>of(
                    DoodlePropEntity::new, MobCategory.MISC)
                    .sized(0.95F, 0.95F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("doodle_prop"));

    private ModEntities() {}
}
