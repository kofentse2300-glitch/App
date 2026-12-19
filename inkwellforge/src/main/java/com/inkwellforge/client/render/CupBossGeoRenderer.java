package com.inkwellforge.client.render;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.entity.boss.AbstractCupBossEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CupBossGeoRenderer<T extends AbstractCupBossEntity> extends GeoEntityRenderer<T> {
    public CupBossGeoRenderer(EntityRendererProvider.Context ctx, String bossId) {
        super(ctx, new BossGeoModel<>(bossId));
        this.shadowRadius = 1.9f;
    }

    @Override
    public void preRender(PoseStack poseStack, T animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, com.mojang.blaze3d.vertex.VertexConsumer buffer,
                          boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        float scale = 1.48f;
        poseStack.scale(scale, scale, scale);
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    public static class BossGeoModel<T extends AbstractCupBossEntity> extends GeoModel<T> {
        private final ResourceLocation geo;
        private final ResourceLocation tex;
        private final ResourceLocation anim;

        public BossGeoModel(String bossId) {
            this.geo = new ResourceLocation(InkwellForgeMod.MOD_ID, "geo/" + bossId + ".geo.json");
            this.tex = new ResourceLocation(InkwellForgeMod.MOD_ID, "textures/entity/" + bossId + ".png");
            this.anim = new ResourceLocation(InkwellForgeMod.MOD_ID, "animations/" + bossId + ".animation.json");
        }

        @Override public ResourceLocation getModelResource(T animatable) { return geo; }
        @Override public ResourceLocation getTextureResource(T animatable) { return tex; }
        @Override public ResourceLocation getAnimationResource(T animatable) { return anim; }
    }
}
