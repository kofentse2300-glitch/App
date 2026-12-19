package com.tacticalarmory.registry;

import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.destruction.CollapsedStructureEntity;
import com.tacticalarmory.injury.RagdollCorpseEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, TacticalArmoryMod.MOD_ID);

    public static final RegistryObject<EntityType<CollapsedStructureEntity>> COLLAPSED_STRUCTURE =
            ENTITY_TYPES.register("collapsed_structure", () ->
                    EntityType.Builder.<CollapsedStructureEntity>of(CollapsedStructureEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .clientTrackingRange(12)
                            .updateInterval(2)
                            .fireImmune()
                            .build(TacticalArmoryMod.MOD_ID + ":collapsed_structure"));

    public static final RegistryObject<EntityType<RagdollCorpseEntity>> RAGDOLL_CORPSE =
            ENTITY_TYPES.register("ragdoll_corpse", () ->
                    EntityType.Builder.<RagdollCorpseEntity>of(RagdollCorpseEntity::new, MobCategory.MISC)
                            .sized(0.85F, 0.35F)
                            .clientTrackingRange(10)
                            .updateInterval(2)
                            .fireImmune()
                            .build(TacticalArmoryMod.MOD_ID + ":ragdoll_corpse"));

    private ModEntities() {}
}
