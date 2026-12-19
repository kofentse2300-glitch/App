package com.mythicfruits.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mythicfruits.client.model.AbilityEffectGeoModel;
import com.mythicfruits.entity.AbilityEffectEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AbilityEffectRenderer extends GeoEntityRenderer<AbilityEffectEntity> {
    public AbilityEffectRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new AbilityEffectGeoModel());
    }

    @Override
    public void render(AbilityEffectEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        float s = entity.getRenderScale();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(-entity.getXRot() * 0.5f));
        poseStack.scale(s, s, s);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0x00F000F0);
        poseStack.popPose();
    }
}
