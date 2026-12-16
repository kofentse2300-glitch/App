package com.ninjagomod.client.render;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.entity.LordGarmadonEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class LordGarmadonRenderer extends GeoEntityRenderer<LordGarmadonEntity> {
    public LordGarmadonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        this.shadowRadius = 0.65F;
    }

    public static class Model extends GeoModel<LordGarmadonEntity> {
        private static final ResourceLocation MODEL =
                new ResourceLocation(NinjagoMod.MOD_ID, "geo/lord_garmadon.geo.json");
        private static final ResourceLocation TEX =
                new ResourceLocation(NinjagoMod.MOD_ID, "textures/entity/lord_garmadon.png");
        private static final ResourceLocation ANIM =
                new ResourceLocation(NinjagoMod.MOD_ID, "animations/lord_garmadon.animation.json");

        @Override
        public ResourceLocation getModelResource(LordGarmadonEntity entity) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(LordGarmadonEntity entity) {
            return TEX;
        }

        @Override
        public ResourceLocation getAnimationResource(LordGarmadonEntity entity) {
            return ANIM;
        }
    }
}
