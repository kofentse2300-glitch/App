package com.miraculousmod.registry;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.entity.AkumaEntity;
import com.miraculousmod.entity.FeatherProjectileEntity;
import com.miraculousmod.entity.MirageDecoyEntity;
import com.miraculousmod.entity.SentimonsterEntity;
import com.miraculousmod.entity.ThrownShieldEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = MiraculousMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MiraculousMod.MOD_ID);

    public static final RegistryObject<EntityType<ThrownShieldEntity>> THROWN_SHIELD =
        ENTITIES.register("thrown_shield", () -> EntityType.Builder.<ThrownShieldEntity>of(ThrownShieldEntity::new, MobCategory.MISC)
            .sized(0.85f, 0.35f).clientTrackingRange(64).updateInterval(2).build("thrown_shield"));

    public static final RegistryObject<EntityType<AkumaEntity>> AKUMA =
        ENTITIES.register("akuma", () -> EntityType.Builder.<AkumaEntity>of(AkumaEntity::new, MobCategory.MISC)
            .sized(0.45f, 0.45f).clientTrackingRange(64).updateInterval(2).build("akuma"));

    public static final RegistryObject<EntityType<FeatherProjectileEntity>> FEATHER_PROJECTILE =
        ENTITIES.register("feather_projectile", () -> EntityType.Builder.<FeatherProjectileEntity>of(FeatherProjectileEntity::new, MobCategory.MISC)
            .sized(0.4f, 0.25f).clientTrackingRange(64).updateInterval(2).build("feather_projectile"));

    public static final RegistryObject<EntityType<MirageDecoyEntity>> MIRAGE_DECOY =
        ENTITIES.register("mirage_decoy", () -> EntityType.Builder.<MirageDecoyEntity>of(MirageDecoyEntity::new, MobCategory.MISC)
            .sized(0.6f, 1.8f).clientTrackingRange(64).updateInterval(4).build("mirage_decoy"));

    public static final RegistryObject<EntityType<SentimonsterEntity>> SENTIMONSTER =
        ENTITIES.register("sentimonster", () -> EntityType.Builder.<SentimonsterEntity>of(SentimonsterEntity::new, MobCategory.CREATURE)
            .sized(0.95f, 2.3f).clientTrackingRange(64).updateInterval(2).build("sentimonster"));

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(SENTIMONSTER.get(), SentimonsterEntity.createAttributes().build());
        event.put(MIRAGE_DECOY.get(), MirageDecoyEntity.createAttributes().build());
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
