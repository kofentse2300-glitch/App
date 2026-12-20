package com.abyssalvoyage.client.render;

import com.abyssalvoyage.AbyssalVoyageMod;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GeoEntitySimpleRenderer<T extends LivingEntity & GeoAnimatable> extends GeoEntityRenderer<T> {
    public GeoEntitySimpleRenderer(EntityRendererProvider.Context ctx, String modelName) {
        super(ctx, new ExplicitEntityGeoModel<>(modelName));
        this.shadowRadius = switch (modelName) {
            case "megalodon" -> 1.8f;
            case "kraken_tentacle" -> 1.0f;
            case "abyssal_manta" -> 1.2f;
            default -> 0.8f;
        };
    }

    private static final class ExplicitEntityGeoModel<T extends LivingEntity & GeoAnimatable> extends GeoModel<T> {
        private final ResourceLocation model;
        private final ResourceLocation texture;
        private final ResourceLocation animation;

        ExplicitEntityGeoModel(String name) {
            this.model = new ResourceLocation(AbyssalVoyageMod.MODID, "geo/entity/" + name + ".geo.json");
            this.texture = new ResourceLocation(AbyssalVoyageMod.MODID, "textures/entity/" + name + ".png");
            this.animation = new ResourceLocation(AbyssalVoyageMod.MODID, "animations/entity/" + name + ".animation.json");
        }

        @Override public ResourceLocation getModelResource(T animatable) { return model; }
        @Override public ResourceLocation getTextureResource(T animatable) { return texture; }
        @Override public ResourceLocation getAnimationResource(T animatable) { return animation; }
    }
}
