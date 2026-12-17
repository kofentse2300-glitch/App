package com.toonphysics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.core.AnimationProfile;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.PartTransform;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Map;

/**
 * Coordinates squash-and-stretch scaling, model-part rearrangement/rubber-hose posing,
 * and un-squashed 3D cartoon overlays (wheel-leg blur & orbiting dizzy stars).
 */
public final class ClientCartoonRenderer {
    private static final ResourceLocation WHEEL_TEX_0 =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/wheel_blur_0.png");
    private static final ResourceLocation WHEEL_TEX_1 =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/wheel_blur_1.png");
    private static final ResourceLocation DIZZY_STAR_TEX =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/dizzy_star.png");

    private ClientCartoonRenderer() {}

    public static void applySquashStretchScale(LivingEntity entity, PoseStack poseStack, float partialTicks) {
        AnimationProfile prof = ClientCartoonState.resolveProfile(entity);
        EntityCartoonState st = ClientCartoonState.peek(entity.getId());
        if (st == null && entity instanceof Player) {
            st = ClientCartoonState.getOrCreate(entity.getId());
        }
        float intensity = prof.squashIntensity * (st == null ? 1.0F : st.activePocketMode.squashBoost);
        float sy = 1.0F;
        if (st != null) {
            if (st.isPancaked()) {
                float wobble = (float) Math.sin((entity.tickCount + partialTicks) * 1.1) * 0.035F;
                sy = 0.14F + wobble;
            } else {
                float velStretch = CartoonMath.targetScaleYFromVelocity(entity.getDeltaMovement().y, intensity);
                st.targetScaleY = velStretch;
                sy = CartoonMath.lerp(1.0F, st.scaleY, CartoonMath.clamp(intensity, 0.0F, 1.8F));
                if (st.coyoteGulpTicks > 0) {
                    sy = Math.max(sy, 1.48F);
                }
                if (prof.stepMode == CartoonMath.StepMode.JELLY) {
                    sy += (float) Math.sin((entity.tickCount + partialTicks) * 0.85) * 0.09F;
                }
            }
        }
        sy = CartoonMath.clamp(sy, 0.12F, 2.4F);
        float sx = CartoonMath.lateralScaleForVolume(sy, st != null && st.isPancaked() ? 1.06F : 0.92F);
        if (Math.abs(sy - 1.0F) > 0.004F || Math.abs(sx - 1.0F) > 0.004F) {
            poseStack.scale(sx, sy, sx);
        }
    }

    public static boolean beforeModelRender(LivingEntityRenderer<?, ?> renderer, LivingEntity entity,
                                            EntityModel<?> model, float partialTicks) {
        Map<String, ModelPart> parts = ModelPartInspector.collectParts(model);
        if (parts.isEmpty()) return false;
        ClientCartoonState.recordDiscoveredParts(entity, new ArrayList<>(parts.keySet()));

        AnimationProfile prof = ClientCartoonState.resolveProfile(entity);
        Map<String, PartTransform> overrides = ClientCartoonState.resolveParts(entity);
        EntityCartoonState st = ClientCartoonState.peek(entity.getId());

        boolean hasProcedural = (entity instanceof Player || !overrides.isEmpty()
                || (st != null && (st.isSuspended() || st.malletSlamTicks > 0 || st.rugPullTicks > 0))
                || prof.idleBounceAmp > 0.01F || prof.locomotiveLean > 0.01F || !prof.clips.isEmpty());
        if (!hasProcedural && overrides.isEmpty()) return false;

        ModelPartInspector.pushSnapshot(parts);
        RubberHoseAnimator.apply(entity, st, prof, overrides, parts, partialTicks);
        return true;
    }

    public static void afterModelRender(EntityModel<?> model) {
        ModelPartInspector.popSnapshot();
    }

    public static void renderPostOverlays(LivingEntityRenderer<?, ?> renderer, LivingEntity entity,
                                          float entityYaw, float partialTicks, PoseStack poseStack,
                                          MultiBufferSource buffer, int packedLight) {
        EntityCartoonState st = ClientCartoonState.peek(entity.getId());
        if (st == null) return;
        AnimationProfile prof = ClientCartoonState.resolveProfile(entity);

        // 1. Twin spinning cartoon wheel-of-feet blur discs when sprinting or coyote-scrambling
        if (prof.wheelLegsEnabled && entity instanceof Player && st.wheelAlpha > 0.08F && !st.isPancaked()) {
            renderWheelLegs(entity, st, prof, partialTicks, poseStack, buffer, packedLight);
        }

        // 2. Un-squashed orbiting golden dizzy stars halo above flattened mobs/players
        if (st.squashedTicks > 0) {
            renderDizzyStars(entity, partialTicks, poseStack, buffer);
        }
    }

    private static void renderWheelLegs(LivingEntity entity, EntityCartoonState st, AnimationProfile prof,
                                        float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
                                        int packedLight) {
        float t = entity.tickCount + partialTicks;
        float bodyYaw = Mth.lerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float alpha = CartoonMath.clamp(st.wheelAlpha, 0.0F, 1.0F);
        ResourceLocation tex = ((entity.tickCount / 2) % 2 == 0) ? WHEEL_TEX_0 : WHEEL_TEX_1;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(tex));
        float spinDeg = t * 46.0F * prof.wheelSpinSpeed;
        float r = 0.44F * (0.75F + 0.25F * alpha);

        poseStack.pushPose();
        poseStack.translate(0.0, 0.36, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        for (int side : new int[]{-1, 1}) {
            poseStack.pushPose();
            poseStack.translate(side * 0.16, 0.0, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(spinDeg * (side == 1 ? 1.0F : 1.08F)));
            // Slight oval squash while running fast
            poseStack.scale(1.18F, 0.92F, 1.0F);
            quad(poseStack, vc, -r, -r, 0, r, r, 0, 1.0F, 1.0F, 1.0F, alpha * 0.94F, packedLight);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void renderDizzyStars(LivingEntity entity, float partialTicks,
                                         PoseStack poseStack, MultiBufferSource buffer) {
        float t = entity.tickCount + partialTicks;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(DIZZY_STAR_TEX));
        double haloY = Math.max(0.58, entity.getBbHeight() + 0.32);
        float radius = 0.56F;
        int count = 4;

        poseStack.pushPose();
        poseStack.translate(0.0, haloY, 0.0);
        for (int i = 0; i < count; i++) {
            double ang = (t * 0.24) + (i * Math.PI * 2.0 / count);
            double sx = Math.cos(ang) * radius;
            double sz = Math.sin(ang) * radius;
            double sy = Math.sin(ang * 2.0 + t * 0.2) * 0.09;
            float size = 0.18F + 0.04F * (float) Math.sin(t * 0.6 + i);
            poseStack.pushPose();
            poseStack.translate(sx, sy, sz);
            poseStack.mulPose(Axis.YP.rotationDegrees((float) (-Math.toDegrees(ang) + t * 8.0)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(t * 14.0F + i * 45.0F));
            quad(poseStack, vc, -size, -size, 0, size, size, 0, 1.0F, 1.0F, 1.0F, 1.0F, LightTexture.FULL_BRIGHT);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    public static void quad(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0,
                            float x1, float y1, float z1, float r, float g, float b, float a, int light) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        Matrix3f norm = pose.normal();
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, x1, y0, z1).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
        vc.vertex(mat, x0, y1, z0).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0, 0, 1).endVertex();
    }
}
