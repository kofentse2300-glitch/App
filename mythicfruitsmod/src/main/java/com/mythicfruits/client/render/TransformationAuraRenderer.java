package com.mythicfruits.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mythicfruits.client.model.TransformationAuraGeoModel;
import com.mythicfruits.entity.TransformationAuraEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TransformationAuraRenderer extends GeoEntityRenderer<TransformationAuraEntity> {
    public TransformationAuraRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new TransformationAuraGeoModel());
    }

    @Override
    public void render(TransformationAuraEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        float grow = 1.0f + Math.min(1.6f, entity.tickCount * 0.08f);
        poseStack.scale(grow, grow, grow);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0x00F000F0);
        poseStack.popPose();
    }
}
