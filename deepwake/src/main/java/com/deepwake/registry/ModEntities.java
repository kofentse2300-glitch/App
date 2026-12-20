package com.deepwake.registry;

import com.deepwake.DeepwakeMod;
import com.deepwake.entity.AbyssalMantaEntity;
import com.deepwake.entity.CustomShipEntity;
import com.deepwake.entity.DeepseaBobberEntity;
import com.deepwake.entity.GiantPiranhaEntity;
import com.deepwake.entity.HarpoonEntity;
import com.deepwake.entity.KrakenTentacleEntity;
import com.deepwake.entity.MegalodonEntity;
import com.deepwake.entity.TranqDartProjectile;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DeepwakeMod.MODID);

    public static final RegistryObject<EntityType<CustomShipEntity>> CUSTOM_SHIP = ENTITIES.register("custom_ship",
            () -> EntityType.Builder.<CustomShipEntity>of(CustomShipEntity::new, MobCategory.MISC)
                    .sized(2.6f, 1.4f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build(DeepwakeMod.MODID + ":custom_ship"));

    public static final RegistryObject<EntityType<KrakenTentacleEntity>> KRAKEN_TENTACLE = ENTITIES.register("kraken_tentacle",
            () -> EntityType.Builder.of(KrakenTentacleEntity::new, MobCategory.MONSTER)
                    .sized(1.6f, 5.2f)
                    .clientTrackingRange(10)
                    .build(DeepwakeMod.MODID + ":kraken_tentacle"));

    public static final RegistryObject<EntityType<MegalodonEntity>> MEGALODON = ENTITIES.register("megalodon",
            () -> EntityType.Builder.of(MegalodonEntity::new, MobCategory.WATER_CREATURE)
                    .sized(3.6f, 2.0f)
                    .clientTrackingRange(12)
                    .build(DeepwakeMod.MODID + ":megalodon"));

    public static final RegistryObject<EntityType<GiantPiranhaEntity>> GIANT_PIRANHA = ENTITIES.register("giant_piranha",
            () -> EntityType.Builder.of(GiantPiranhaEntity::new, MobCategory.WATER_CREATURE)
                    .sized(1.8f, 1.3f)
                    .clientTrackingRange(10)
                    .build(DeepwakeMod.MODID + ":giant_piranha"));

    public static final RegistryObject<EntityType<AbyssalMantaEntity>> ABYSSAL_MANTA = ENTITIES.register("abyssal_manta",
            () -> EntityType.Builder.of(AbyssalMantaEntity::new, MobCategory.WATER_CREATURE)
                    .sized(2.6f, 0.9f)
                    .clientTrackingRange(10)
                    .build(DeepwakeMod.MODID + ":abyssal_manta"));

    public static final RegistryObject<EntityType<DeepseaBobberEntity>> DEEPSEA_BOBBER = ENTITIES.register("deepsea_bobber",
            () -> EntityType.Builder.<DeepseaBobberEntity>of(DeepseaBobberEntity::new, MobCategory.MISC)
                    .sized(0.35f, 0.35f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build(DeepwakeMod.MODID + ":deepsea_bobber"));

    public static final RegistryObject<EntityType<TranqDartProjectile>> TRANQ_DART = ENTITIES.register("tranq_dart",
            () -> EntityType.Builder.<TranqDartProjectile>of(TranqDartProjectile::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(DeepwakeMod.MODID + ":tranq_dart"));

    public static final RegistryObject<EntityType<HarpoonEntity>> HARPOON = ENTITIES.register("harpoon",
            () -> EntityType.Builder.<HarpoonEntity>of(HarpoonEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(DeepwakeMod.MODID + ":harpoon"));

    private ModEntities() {}
}
