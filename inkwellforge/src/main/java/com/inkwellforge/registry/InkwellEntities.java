package com.inkwellforge.registry;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.entity.boss.BaronRootBossEntity;
import com.inkwellforge.entity.boss.BrassAutomatonBossEntity;
import com.inkwellforge.entity.boss.KingRollerBossEntity;
import com.inkwellforge.entity.projectile.BossAttackProjectile;
import com.inkwellforge.entity.projectile.InkShotProjectile;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class InkwellEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, InkwellForgeMod.MOD_ID);

    public static final RegistryObject<EntityType<BaronRootBossEntity>> BARON_ROOT =
            ENTITIES.register("baron_root", () -> EntityType.Builder.of(BaronRootBossEntity::new, MobCategory.MONSTER)
                    .sized(2.4f, 3.6f)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build("baron_root"));

    public static final RegistryObject<EntityType<BrassAutomatonBossEntity>> BRASS_AUTOMATON =
            ENTITIES.register("brass_automaton", () -> EntityType.Builder.of(BrassAutomatonBossEntity::new, MobCategory.MONSTER)
                    .sized(2.6f, 4.2f)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build("brass_automaton"));

    public static final RegistryObject<EntityType<KingRollerBossEntity>> KING_ROLLER =
            ENTITIES.register("king_roller", () -> EntityType.Builder.of(KingRollerBossEntity::new, MobCategory.MONSTER)
                    .sized(2.2f, 3.8f)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build("king_roller"));

    public static final RegistryObject<EntityType<InkShotProjectile>> INK_SHOT =
            ENTITIES.register("ink_shot", () -> EntityType.Builder.<InkShotProjectile>of(InkShotProjectile::new, MobCategory.MISC)
                    .sized(0.45f, 0.45f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("ink_shot"));

    public static final RegistryObject<EntityType<BossAttackProjectile>> BOSS_PROJECTILE =
            ENTITIES.register("boss_projectile", () -> EntityType.Builder.<BossAttackProjectile>of(BossAttackProjectile::new, MobCategory.MISC)
                    .sized(0.65f, 0.65f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("boss_projectile"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(BARON_ROOT.get(), BaronRootBossEntity.createAttributes().build());
        event.put(BRASS_AUTOMATON.get(), BrassAutomatonBossEntity.createAttributes().build());
        event.put(KING_ROLLER.get(), KingRollerBossEntity.createAttributes().build());
    }

    private InkwellEntities() {}
}
