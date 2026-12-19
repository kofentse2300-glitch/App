package com.yonkofruits.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.entity.TransformationAvatarEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TransformationAvatarGeoRenderer extends GeoEntityRenderer<TransformationAvatarEntity> {
    public TransformationAvatarGeoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(TransformationAvatarEntity animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "geo/" + safeModel(animatable.getModelId()) + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(TransformationAvatarEntity animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "textures/entity/" + safeModel(animatable.getModelId()) + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(TransformationAvatarEntity animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "animations/" + safeModel(animatable.getModelId()) + ".animation.json");
            }

            private String safeModel(String raw) {
                return switch (raw) {
                    case "nika_avatar", "dragon_hybrid", "dragon_beast", "magnet_mech", "phoenix_hybrid", "phoenix_beast" -> raw;
                    default -> "nika_avatar";
                };
            }
        });
        this.shadowRadius = 0.0f;
    }

    @Override
    public RenderType getRenderType(TransformationAvatarEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void render(TransformationAvatarEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        float s = entity.getScale();
        poseStack.scale(s, s, s);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0xF000F0);
        poseStack.popPose();
    }
}
