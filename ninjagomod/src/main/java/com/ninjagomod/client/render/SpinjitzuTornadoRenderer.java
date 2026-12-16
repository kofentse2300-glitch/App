package com.ninjagomod.client.render;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.entity.SpinjitzuTornadoEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SpinjitzuTornadoRenderer extends GeoEntityRenderer<SpinjitzuTornadoEntity> {
    public SpinjitzuTornadoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(SpinjitzuTornadoEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    public static class Model extends GeoModel<SpinjitzuTornadoEntity> {
        private static final ResourceLocation MODEL =
                new ResourceLocation(NinjagoMod.MOD_ID, "geo/spinjitzu_tornado.geo.json");
        private static final ResourceLocation ANIM =
                new ResourceLocation(NinjagoMod.MOD_ID, "animations/spinjitzu_tornado.animation.json");

        @Override
        public ResourceLocation getModelResource(SpinjitzuTornadoEntity entity) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(SpinjitzuTornadoEntity entity) {
            if (entity.isDarkMode()) {
                return new ResourceLocation(NinjagoMod.MOD_ID, "textures/entity/tornado_dark.png");
            }
            String id = entity.getElement().getId();
            if ("none".equals(id)) id = "golden";
            return new ResourceLocation(NinjagoMod.MOD_ID, "textures/entity/tornado_" + id + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(SpinjitzuTornadoEntity entity) {
            return ANIM;
        }
    }
}
