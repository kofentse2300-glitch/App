package com.mythicfruits.client.model;

import com.mythicfruits.MythicFruitsMod;
import com.mythicfruits.entity.AbilityEffectEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AbilityEffectGeoModel extends GeoModel<AbilityEffectEntity> {
    @Override public ResourceLocation getModelResource(AbilityEffectEntity e) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "geo/entity/" + e.getModelName() + ".geo.json");
    }
    @Override public ResourceLocation getTextureResource(AbilityEffectEntity e) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "textures/entity/" + e.getModelName() + ".png");
    }
    @Override public ResourceLocation getAnimationResource(AbilityEffectEntity e) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "animations/entity/" + e.getModelName() + ".animation.json");
    }
}
