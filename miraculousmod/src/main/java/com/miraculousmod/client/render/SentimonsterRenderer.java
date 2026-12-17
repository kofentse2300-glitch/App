package com.miraculousmod.client.render;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.entity.SentimonsterEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class SentimonsterRenderer extends GeoEntityRenderer<SentimonsterEntity> {
    public SentimonsterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        this.shadowRadius = 0.65f;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public RenderType getRenderType(SentimonsterEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    public static class Model extends GeoModel<SentimonsterEntity> {
        private static final ResourceLocation GEO = new ResourceLocation(MiraculousMod.MOD_ID, "geo/sentimonster.geo.json");
        private static final ResourceLocation TEX = new ResourceLocation(MiraculousMod.MOD_ID, "textures/entity/sentimonster.png");
        private static final ResourceLocation ANIM = new ResourceLocation(MiraculousMod.MOD_ID, "animations/sentimonster.animation.json");

        @Override public ResourceLocation getModelResource(SentimonsterEntity e) { return GEO; }
        @Override public ResourceLocation getTextureResource(SentimonsterEntity e) { return TEX; }
        @Override public ResourceLocation getAnimationResource(SentimonsterEntity e) { return ANIM; }
    }
}
