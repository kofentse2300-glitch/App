package com.portalgun.registry;

import com.portalgun.PortalGunMod;
import com.portalgun.entity.PortalBoltEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, PortalGunMod.MOD_ID);

    public static final RegistryObject<EntityType<PortalBoltEntity>> PORTAL_BOLT =
        ENTITIES.register("portal_bolt", () -> EntityType.Builder.<PortalBoltEntity>of(
                PortalBoltEntity::new, MobCategory.MISC)
            .sized(0.28f, 0.28f)
            .clientTrackingRange(128)
            .updateInterval(1)
            .noSave()
            .noSummon()
            .fireImmune()
            .build(PortalGunMod.MOD_ID + ":portal_bolt"));

    private ModEntities() {}
}
