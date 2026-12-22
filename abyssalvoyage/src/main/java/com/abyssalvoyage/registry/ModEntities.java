package com.abyssalvoyage.registry;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.entity.AbyssalMantaEntity;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.entity.DeepseaBobberEntity;
import com.abyssalvoyage.entity.GiantPiranhaEntity;
import com.abyssalvoyage.entity.HarpoonEntity;
import com.abyssalvoyage.entity.KrakenEntity;
import com.abyssalvoyage.entity.KrakenTentacleEntity;
import com.abyssalvoyage.entity.MegalodonEntity;
import com.abyssalvoyage.entity.TranqDartProjectile;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AbyssalVoyageMod.MODID);

    public static final RegistryObject<EntityType<CustomShipEntity>> CUSTOM_SHIP = ENTITIES.register("custom_ship",
            () -> EntityType.Builder.<CustomShipEntity>of(CustomShipEntity::new, MobCategory.MISC)
                    .sized(2.6f, 1.4f)
                    .clientTrackingRange(16)
                    .updateInterval(Integer.MAX_VALUE)
                    .fireImmune()
                    .build(AbyssalVoyageMod.MODID + ":custom_ship"));

    public static final RegistryObject<EntityType<KrakenTentacleEntity>> KRAKEN_TENTACLE = ENTITIES.register("kraken_tentacle",
            () -> EntityType.Builder.of(KrakenTentacleEntity::new, MobCategory.MONSTER)
                    .sized(1.6f, 5.2f)
                    .clientTrackingRange(10)
                    .build(AbyssalVoyageMod.MODID + ":kraken_tentacle"));

    public static final RegistryObject<EntityType<KrakenEntity>> KRAKEN = ENTITIES.register("kraken",
            () -> EntityType.Builder.of(KrakenEntity::new, MobCategory.WATER_CREATURE)
                    .sized(2.6f, 2.2f)
                    .clientTrackingRange(10)
                    .build(AbyssalVoyageMod.MODID + ":kraken"));

    public static final RegistryObject<EntityType<MegalodonEntity>> MEGALODON = ENTITIES.register("megalodon",
            () -> EntityType.Builder.of(MegalodonEntity::new, MobCategory.WATER_CREATURE)
                    .sized(3.6f, 2.0f)
                    .clientTrackingRange(12)
                    .build(AbyssalVoyageMod.MODID + ":megalodon"));

    public static final RegistryObject<EntityType<GiantPiranhaEntity>> GIANT_PIRANHA = ENTITIES.register("giant_piranha",
            () -> EntityType.Builder.of(GiantPiranhaEntity::new, MobCategory.WATER_CREATURE)
                    .sized(1.8f, 1.3f)
                    .clientTrackingRange(10)
                    .build(AbyssalVoyageMod.MODID + ":giant_piranha"));

    public static final RegistryObject<EntityType<AbyssalMantaEntity>> ABYSSAL_MANTA = ENTITIES.register("abyssal_manta",
            () -> EntityType.Builder.of(AbyssalMantaEntity::new, MobCategory.WATER_CREATURE)
                    .sized(2.6f, 0.9f)
                    .clientTrackingRange(10)
                    .build(AbyssalVoyageMod.MODID + ":abyssal_manta"));

    public static final RegistryObject<EntityType<DeepseaBobberEntity>> DEEPSEA_BOBBER = ENTITIES.register("deepsea_bobber",
            () -> EntityType.Builder.<DeepseaBobberEntity>of(DeepseaBobberEntity::new, MobCategory.MISC)
                    .sized(0.35f, 0.35f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build(AbyssalVoyageMod.MODID + ":deepsea_bobber"));

    public static final RegistryObject<EntityType<TranqDartProjectile>> TRANQ_DART = ENTITIES.register("tranq_dart",
            () -> EntityType.Builder.<TranqDartProjectile>of(TranqDartProjectile::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(AbyssalVoyageMod.MODID + ":tranq_dart"));

    public static final RegistryObject<EntityType<HarpoonEntity>> HARPOON = ENTITIES.register("harpoon",
            () -> EntityType.Builder.<HarpoonEntity>of(HarpoonEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(AbyssalVoyageMod.MODID + ":harpoon"));

    private ModEntities() {}
}
