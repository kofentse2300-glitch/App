package com.webslinger.registry;

import com.webslinger.WebSlingerMod;
import com.webslinger.entity.WebBallEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    private ModEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, WebSlingerMod.MODID);

    public static final RegistryObject<EntityType<WebBallEntity>> WEB_BALL = ENTITIES.register("web_ball",
            () -> EntityType.Builder.<WebBallEntity>of(WebBallEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10)
                    .build("web_ball"));
}
