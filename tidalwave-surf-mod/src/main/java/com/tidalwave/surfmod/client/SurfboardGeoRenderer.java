package com.tidalwave.surfmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tidalwave.surfmod.entity.AbstractSurfboardEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SurfboardGeoRenderer<T extends AbstractSurfboardEntity & GeoAnimatable> extends GeoEntityRenderer<T> {

    public SurfboardGeoRenderer(EntityRendererProvider.Context context) {
        super(context, new SurfboardGeoModel<>());
        this.shadowRadius = 0.65f;
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    protected void applyRotations(T entity, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        // GeckoLib applies the facing (180 - yaw) itself. Hand it the board's own interpolated yaw
        // so this works whatever the base class passes for non-living entities, and don't rotate again.
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        super.applyRotations(entity, poseStack, ageInTicks, yaw, partialTick);

        // Pitch is "nose down" positive and roll is "right rail down" positive. The model's nose is -Z,
        // so a positive X rotation lifts the nose and a positive Z rotation lifts the right side: negate both.
        poseStack.mulPose(Axis.XP.rotationDegrees(-entity.getBoardPitch()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-entity.getBoardRoll()));
    }
}
