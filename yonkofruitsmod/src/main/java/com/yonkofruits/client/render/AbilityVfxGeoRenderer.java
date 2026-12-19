package com.yonkofruits.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.entity.AbilityVfxEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class AbilityVfxGeoRenderer extends GeoEntityRenderer<AbilityVfxEntity> {
    public AbilityVfxGeoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(AbilityVfxEntity animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "geo/" + safeModel(animatable.getModelId()) + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(AbilityVfxEntity animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "textures/entity/" + safeModel(animatable.getModelId()) + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(AbilityVfxEntity animatable) {
                return new ResourceLocation(YonkoFruitsMod.MOD_ID, "animations/" + safeModel(animatable.getModelId()) + ".animation.json");
            }

            private String safeModel(String raw) {
                return switch (raw) {
                    case "nika_fist", "dragon_beast", "dragon_hybrid", "magnet_mech",
                         "magnet_cannon", "magnet_bull", "phoenix_beast", "phoenix_hybrid",
                         "tornado_vortex", "beam_bolt", "shockwave_ring", "nika_avatar" -> raw;
                    default -> "shockwave_ring";
                };
            }
        });
        this.shadowRadius = 0.0f;
    }

    @Override
    public RenderType getRenderType(AbilityVfxEntity animatable, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    @Override
    public void render(AbilityVfxEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        poseStack.pushPose();
        float s = entity.getScale();
        float agePct = Math.min(1.0f, (entity.tickCount + partialTick) / Math.max(1.0f, entity.getLifeTicks()));
        if (entity.getModelId().equals("shockwave_ring")) {
            s *= (0.4f + agePct * 2.2f);
        }
        poseStack.scale(s, s, s);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, 0xF000F0);
        poseStack.popPose();
    }
}
