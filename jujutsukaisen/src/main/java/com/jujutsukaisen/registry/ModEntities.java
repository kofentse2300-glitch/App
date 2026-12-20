package com.jujutsukaisen.registry;

import com.jujutsukaisen.JujutsuKaisenMod;
import com.jujutsukaisen.entity.vfx.CursedVfxEntity;
import com.jujutsukaisen.entity.vfx.MalevolentShrineEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, JujutsuKaisenMod.MOD_ID);

    public static final RegistryObject<EntityType<CursedVfxEntity>> CURSED_VFX = ENTITIES.register(
            "cursed_vfx",
            () -> EntityType.Builder.<CursedVfxEntity>of(CursedVfxEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(160)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build("cursed_vfx")
    );

    public static final RegistryObject<EntityType<MalevolentShrineEntity>> MALEVOLENT_SHRINE = ENTITIES.register(
            "malevolent_shrine",
            () -> EntityType.Builder.<MalevolentShrineEntity>of(MalevolentShrineEntity::new, MobCategory.MISC)
                    .sized(4.0F, 6.0F)
                    .clientTrackingRange(192)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build("malevolent_shrine")
    );

    private ModEntities() {}
}
