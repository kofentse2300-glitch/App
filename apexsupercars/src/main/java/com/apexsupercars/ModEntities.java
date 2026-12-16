package com.apexsupercars;

import com.apexsupercars.entity.SupercarEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ApexSupercarsMod.MODID);

    public static final RegistryObject<EntityType<SupercarEntity>> APEX_SUPERCAR =
            ENTITIES.register("apex_supercar",
                    () -> EntityType.Builder.<SupercarEntity>of(SupercarEntity::new, MobCategory.MISC)
                            .sized(2.15F, 1.28F)
                            .clientTrackingRange(16)
                            .updateInterval(1)
                            .fireImmune()
                            .build("apex_supercar"));
}
