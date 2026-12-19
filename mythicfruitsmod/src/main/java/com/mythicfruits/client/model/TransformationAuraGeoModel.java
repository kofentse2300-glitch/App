package com.mythicfruits.client.model;

import com.mythicfruits.MythicFruitsMod;
import com.mythicfruits.entity.TransformationAuraEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TransformationAuraGeoModel extends GeoModel<TransformationAuraEntity> {
    @Override public ResourceLocation getModelResource(TransformationAuraEntity e) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "geo/entity/transform_aura.geo.json");
    }
    @Override public ResourceLocation getTextureResource(TransformationAuraEntity e) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "textures/entity/transform_aura.png");
    }
    @Override public ResourceLocation getAnimationResource(TransformationAuraEntity e) {
        return new ResourceLocation(MythicFruitsMod.MOD_ID, "animations/entity/transform_aura.animation.json");
    }
}
