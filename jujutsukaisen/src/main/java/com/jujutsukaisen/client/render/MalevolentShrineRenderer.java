package com.jujutsukaisen.client.render;

import com.jujutsukaisen.entity.vfx.MalevolentShrineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MalevolentShrineRenderer extends GeoEntityRenderer<MalevolentShrineEntity> {
    public MalevolentShrineRenderer(EntityRendererProvider.Context context) {
        super(context, new MalevolentShrineModel());
        this.shadowRadius = 0.0F;
        this.addRenderLayer(new ShrineGlowLayer(this));
    }

    @Override
    public RenderType getRenderType(MalevolentShrineEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void preRender(PoseStack poseStack, MalevolentShrineEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        poseStack.mulPose(Axis.YP.rotationDegrees(-animatable.getYRot()));
        float s = animatable.getShrineScale();
        poseStack.scale(s, s, s);
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
