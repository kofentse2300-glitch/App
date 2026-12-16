package com.ninjagomod.client.render;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.entity.LegoNpcEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class LegoNpcRenderer extends GeoEntityRenderer<LegoNpcEntity> {
    public LegoNpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        this.shadowRadius = 0.45F;
    }

    public static class Model extends GeoModel<LegoNpcEntity> {
        private static final ResourceLocation MODEL =
                new ResourceLocation(NinjagoMod.MOD_ID, "geo/lego_npc.geo.json");
        private static final ResourceLocation ANIM =
                new ResourceLocation(NinjagoMod.MOD_ID, "animations/lego_npc.animation.json");

        @Override
        public ResourceLocation getModelResource(LegoNpcEntity entity) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(LegoNpcEntity entity) {
            return new ResourceLocation(NinjagoMod.MOD_ID,
                    "textures/entity/lego_" + entity.getRole().getTexKey() + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(LegoNpcEntity entity) {
            return ANIM;
        }
    }
}
