package com.deepwake.client.render;

import com.deepwake.DeepwakeMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class GeoItemSimpleRenderer<T extends Item & GeoAnimatable> extends GeoItemRenderer<T> {
    public GeoItemSimpleRenderer(String modelName) {
        super(new ExplicitItemGeoModel<>(modelName));
    }

    private static final class ExplicitItemGeoModel<T extends Item & GeoAnimatable> extends GeoModel<T> {
        private final ResourceLocation model;
        private final ResourceLocation texture;
        private final ResourceLocation animation;

        ExplicitItemGeoModel(String name) {
            this.model = new ResourceLocation(DeepwakeMod.MODID, "geo/item/" + name + ".geo.json");
            this.texture = new ResourceLocation(DeepwakeMod.MODID, "textures/item/" + name + ".png");
            this.animation = new ResourceLocation(DeepwakeMod.MODID, "animations/item/" + name + ".animation.json");
        }

        @Override public ResourceLocation getModelResource(T animatable) { return model; }
        @Override public ResourceLocation getTextureResource(T animatable) { return texture; }
        @Override public ResourceLocation getAnimationResource(T animatable) { return animation; }
    }
}
