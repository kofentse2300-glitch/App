package com.toonphysics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.client.render.RenderHelper3D;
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
 * Coordinates exaggerated squash-and-stretch, wall-splat sticker flattening,
 * pinwheel end-over-end tumble, air-stomp spin, model-part rearrangement,
 * HUGE layered twin wheel-of-feet blurs, and 3D extruded orbiting golden dizzy stars!
 */
public final class ClientCartoonRenderer {
    private static final ResourceLocation WHEEL_TEX_0 =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/wheel_blur_0.png");
    private static final ResourceLocation WHEEL_TEX_1 =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/wheel_blur_1.png");

    private ClientCartoonRenderer() {}

    public static void applySquashStretchScale(LivingEntity entity, PoseStack poseStack, float partialTicks) {
        AnimationProfile prof = ClientCartoonState.resolveProfile(entity);
        EntityCartoonState st = ClientCartoonState.peek(entity.getId());
        if (st == null && entity instanceof Player) {
            st = ClientCartoonState.getOrCreate(entity.getId());
        }
        float t = entity.tickCount + partialTicks;

        // 1. WALL-SPLAT sticker! Pressed flat (0.07) flush against the vertical wall face!
        if (st != null && st.wallSplatTicks > 0) {
            float bodyYaw = Mth.lerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
            float wallYaw = (float) Math.toDegrees(Math.atan2(st.wallNormalX, st.wallNormalZ));
            float peel = st.wallSplatTicks < 6 ? (1.0F - st.wallSplatTicks / 6.0F) * 0.25F : 0.0F;
            float wob = (float) Math.sin(t * 1.4F) * 0.06F;
            // Align local +Z directly with world wall normal under R_y(180-bodyYaw) * scale(-1,-1,1)
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw - wallYaw));
            poseStack.translate(0.0, 0.0, -(0.26 - peel));
            poseStack.scale(1.52F + wob, 1.34F - wob, 0.075F + peel * 0.6F);
            return;
        }

        // 2. PINWHEEL HOME-RUN TUMBLE! Spins wildly end-over-end around torso center!
        if (st != null && st.pinwheelTicks > 0) {
            float sx = st.spinX + st.spinVelX * partialTicks;
            float sz = st.spinZ + st.spinVelZ * partialTicks;
            // After scale(-1,-1,1), feet sit at y=0 and torso center sits at y=-0.85
            poseStack.translate(0.0, -0.85, 0.0);
            poseStack.mulPose(Axis.XP.rotationDegrees(sx));
            poseStack.mulPose(Axis.ZP.rotationDegrees(sz));
            poseStack.scale(0.88F, 1.28F, 0.88F);
            poseStack.translate(0.0, 0.85, 0.0);
            return;
        }

        // 3. METEOR AIR-STOMP spinning drill missile!
        if (st != null && st.airStompTicks != 0) {
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 58.0F));
            if (st.airStompTicks < 0) {
                poseStack.scale(1.38F, 0.58F, 1.38F); // tucked anticipation coil
            } else {
                poseStack.scale(0.68F, 1.78F, 0.68F); // blazing vertical rocket!
            }
            return;
        }

        // 4. Exaggerated volume-preserving squash & stretch
        float intensity = prof.squashIntensity * (st == null ? 1.0F : st.activePocketMode.squashBoost);
        float sy = 1.0F;
        if (st != null) {
            if (st.isPancaked()) {
                float wobble = (float) Math.sin(t * 1.35F) * 0.025F;
                sy = 0.08F + wobble;
            } else {
                float velStretch = CartoonMath.targetScaleYFromVelocity(entity.getDeltaMovement().y, intensity);
                st.targetScaleY = velStretch;
                sy = CartoonMath.lerp(1.0F, st.scaleY, CartoonMath.clamp(intensity, 0.0F, 2.2F));
                if (st.coyoteGulpTicks > 0) {
                    sy = Math.max(sy, 1.82F);
                } else if (st.peelOutTicks > 0) {
                    sy = Math.min(sy, 0.72F);
                }
                if (prof.stepMode == CartoonMath.StepMode.JELLY) {
                    sy += (float) Math.sin(t * 0.95F) * 0.14F;
                }
            }
        }
        sy = CartoonMath.clamp(sy, 0.07F, 2.75F);
        float sx = CartoonMath.lateralScaleForVolume(sy, st != null && st.isPancaked() ? 1.22F : 1.04F);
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
                || (st != null && (st.isSuspended() || st.malletSlamTicks > 0 || st.malletWhackTicks > 0
                || st.rugPullTicks > 0 || st.skidTicks > 0 || st.wallSplatTicks > 0))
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

        // 1. HUGE thick twin triple-layered spinning cartoon wheel-of-feet blur discs!
        if (prof.wheelLegsEnabled && entity instanceof Player && st.wheelAlpha > 0.06F
                && !st.isPancaked() && st.airStompTicks == 0) {
            renderWheelLegs(entity, st, prof, partialTicks, poseStack, buffer, packedLight);
        }

        // 2. Un-squashed 3D extruded orbiting golden dizzy stars right above pancaked/wall-splatted mobs!
        if (st.squashedTicks > 0 || st.wallSplatTicks > 0) {
            renderDizzyStars(entity, st, partialTicks, poseStack, buffer);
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
        float spinDeg = t * 68.0F * prof.wheelSpinSpeed;
        boolean frantic = st.peelOutTicks > 0 || st.coyoteTicksLeft > 0;
        float r = (frantic ? 0.74F : 0.64F) * (0.72F + 0.28F * alpha);

        poseStack.pushPose();
        poseStack.translate(0.0, 0.44, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        for (int side : new int[]{-1, 1}) {
            // 3 staggered planes per wheel for unmistakable thick 3D figure-8 presence from every angle!
            for (int layer = -1; layer <= 1; layer++) {
                poseStack.pushPose();
                poseStack.translate(side * (0.19F + layer * 0.055F), layer * 0.015F, 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(90.0F + layer * 14.0F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(spinDeg * (side == 1 ? 1.0F : 1.12F) + layer * 52.0F));
                poseStack.scale(frantic ? 1.12F : 1.38F, frantic ? 1.06F : 0.88F, 1.0F);
                float la = alpha * (layer == 0 ? 0.96F : 0.56F);
                quad(poseStack, vc, -r, -r, 0, r, r, 0, 1.0F, 1.0F, 1.0F, la, LightTexture.FULL_BRIGHT);
                poseStack.popPose();
            }
        }
        poseStack.popPose();
    }

    private static void renderDizzyStars(LivingEntity entity, EntityCartoonState st, float partialTicks,
                                         PoseStack poseStack, MultiBufferSource buffer) {
        float t = entity.tickCount + partialTicks;
        // Rest cleanly right above the ACTUAL flattened pancake height (not 2 blocks in the sky!)
        double haloY = st.isPancaked() ? 0.56 : (entity.getBbHeight() + 0.42);
        float radius = st.isPancaked() ? 0.68F : 0.62F;
        int count = 5;

        poseStack.pushPose();
        poseStack.translate(0.0, haloY, 0.0);
        // Subtle tilted wobbly comic orbit ring
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(t * 0.18F) * 14.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees((float) Math.cos(t * 0.15F) * 10.0F));

        VertexConsumer tvc = buffer.getBuffer(RenderType.entityTranslucent(RenderHelper3D.WHITE));
        RenderHelper3D.ring3D(poseStack, tvc, radius - 0.025F, radius + 0.025F, 24,
                1.0F, 0.92F, 0.45F, 0.55F, LightTexture.FULL_BRIGHT);

        for (int i = 0; i < count; i++) {
            double ang = (t * 0.30) + (i * Math.PI * 2.0 / count);
            double sx = Math.cos(ang) * radius;
            double sz = Math.sin(ang) * radius;
            double sy = Math.sin(ang * 2.0 + t * 0.25) * 0.09;
            float size = 0.175F + 0.038F * (float) Math.sin(t * 0.7 + i);
            int col = (i % 2 == 0) ? 0xFFFFD833 : 0xFFFFF8C8;
            poseStack.pushPose();
            poseStack.translate(sx, sy, sz);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 14.0F + i * 72.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(t * 18.0F));
            RenderHelper3D.star3D(poseStack, buffer, 0, 0, 0, size, size * 0.44F, 0.032F,
                    col, LightTexture.FULL_BRIGHT, 0.020F);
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
