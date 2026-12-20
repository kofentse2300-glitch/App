package com.jujutsukaisen.client.render;

import com.jujutsukaisen.entity.vfx.MalevolentShrineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Second-pass additive FULL_BRIGHT emissive render layer lighting up the Malevolent Shrine's
 * twin crimson eyes and floating cursed seal halo against the dark obsidian/bone body.
 */
public class ShrineGlowLayer extends GeoRenderLayer<MalevolentShrineEntity> {
    public ShrineGlowLayer(GeoRenderer<MalevolentShrineEntity> entityRenderer) {
        super(entityRenderer);
    }

    @Override
    public void render(PoseStack poseStack, MalevolentShrineEntity animatable, BakedGeoModel bakedModel,
                       RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                       float partialTick, int packedLight, int packedOverlay) {
        RenderType glowType = JujutsuRenderTypes.cursedAdditive(TextureAssets.getShrineGlowMaskTexture());
        float pulse = 0.78F + 0.22F * Mth.sin((animatable.tickCount + partialTick) * 0.22F);
        getRenderer().reRender(
                bakedModel, poseStack, bufferSource, animatable,
                glowType, bufferSource.getBuffer(glowType),
                partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                1.0F, 0.24F * pulse, 0.30F * pulse, pulse
        );
    }
}
