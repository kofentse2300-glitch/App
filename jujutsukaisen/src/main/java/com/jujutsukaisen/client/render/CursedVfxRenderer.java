package com.jujutsukaisen.client.render;

import com.jujutsukaisen.entity.vfx.CursedVfxEntity;
import com.jujutsukaisen.entity.vfx.VfxModelType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CursedVfxRenderer extends GeoEntityRenderer<CursedVfxEntity> {
    public CursedVfxRenderer(EntityRendererProvider.Context context) {
        super(context, new CursedVfxModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(CursedVfxEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        VfxModelType type = animatable.getModelType();
        if (!type.isAdditive()) {
            return JujutsuRenderTypes.cursedTranslucentNoCull(texture);
        }
        float t = animatable.tickCount + partialTick;
        float speed = type.getScrollSpeed();
        return JujutsuRenderTypes.cursedEmissiveScroll(texture, t * speed, t * speed * 0.62F);
    }

    @Override
    public void preRender(PoseStack poseStack, CursedVfxEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        VfxModelType type = animatable.getModelType();
        float p = animatable.getProgress(partialTick);
        float popIn = Math.min(1.0F, p / (type == VfxModelType.DOMAIN_BARRIER ? 0.18F : 0.14F));
        float fadeOut = p > 0.72F ? 1.0F - (p - 0.72F) / 0.28F : 1.0F;

        // Align directional slash arcs and spatial cracks along entity yaw/pitch
        if (type == VfxModelType.SLASH_ARC || type == VfxModelType.SPATIAL_CRACK) {
            poseStack.mulPose(Axis.YP.rotationDegrees(-animatable.getYRot()));
            poseStack.mulPose(Axis.XP.rotationDegrees(animatable.getXRot()));
        }

        float scaleFactor = type == VfxModelType.DOMAIN_BARRIER
                ? easeOutCubic(popIn)
                : (0.28F + 0.72F * easeOutCubic(popIn));
        float easedScale = animatable.getVfxScale() * scaleFactor;
        poseStack.scale(easedScale, easedScale, easedScale);

        int color = animatable.getColor();
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float baseAlpha = type == VfxModelType.DOMAIN_BARRIER ? 0.62F : 1.0F;
        float a = Mth.clamp(fadeOut * popIn * baseAlpha, 0.0F, 1.0F);

        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender,
                partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, a);
    }

    @Override
    public void actuallyRender(PoseStack poseStack, CursedVfxEntity animatable, BakedGeoModel model,
                               RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                               boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        VfxModelType type = animatable.getModelType();
        int color = animatable.getColor();
        float p = animatable.getProgress(partialTick);
        float fadeOut = p > 0.72F ? 1.0F - (p - 0.72F) / 0.28F : 1.0F;
        float popIn = Math.min(1.0F, p / (type == VfxModelType.DOMAIN_BARRIER ? 0.18F : 0.14F));
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float baseAlpha = type == VfxModelType.DOMAIN_BARRIER ? 0.62F : 1.0F;
        float a = Mth.clamp(fadeOut * popIn * baseAlpha, 0.0F, 1.0F);

        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer,
                isReRender, partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, a);
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }
}
