package com.jujutsukaisen.client.render;

import com.jujutsukaisen.entity.vfx.CursedVfxEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
        float scrollU = (animatable.tickCount + partialTick) * 0.025F;
        float scrollV = (animatable.tickCount + partialTick) * 0.015F;
        return JujutsuRenderTypes.cursedEmissiveScroll(texture, scrollU, scrollV);
    }

    @Override
    public void preRender(PoseStack poseStack, CursedVfxEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        float p = animatable.getProgress(partialTick);
        float popIn = Math.min(1.0F, p / 0.15F);
        float fadeOut = p > 0.72F ? 1.0F - (p - 0.72F) / 0.28F : 1.0F;
        float easedScale = animatable.getVfxScale() * (0.25F + 0.75F * easeOutCubic(popIn)) * (0.85F + 0.15F * fadeOut);
        poseStack.scale(easedScale, easedScale, easedScale);

        int color = animatable.getColor();
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float a = Mth.clamp(fadeOut * popIn, 0.0F, 1.0F);

        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender,
                partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, a);
    }

    @Override
    public void actuallyRender(PoseStack poseStack, CursedVfxEntity animatable, BakedGeoModel model,
                               RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                               boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        int color = animatable.getColor();
        float p = animatable.getProgress(partialTick);
        float fadeOut = p > 0.72F ? 1.0F - (p - 0.72F) / 0.28F : 1.0F;
        float popIn = Math.min(1.0F, p / 0.15F);
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float a = Mth.clamp(fadeOut * popIn, 0.0F, 1.0F);

        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer,
                isReRender, partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, a);
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }
}
