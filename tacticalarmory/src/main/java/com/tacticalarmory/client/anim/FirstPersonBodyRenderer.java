package com.tacticalarmory.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class FirstPersonBodyRenderer {
    public static void renderOwnBody(PoseStack poseStack, MultiBufferSource bufferSource, float partialTick, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player == null || !mc.options.getCameraType().isFirstPerson()) return;

        // Only draw torso & legs when looking downward enough or striding so the center view stays clean
        float pitch = player.getViewXRot(partialTick);
        if (pitch < 16.0F) return;

        ResourceLocation skin = player.getSkinTextureLocation();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entitySolid(skin));

        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float walkSpeed = player.walkAnimation.speed(partialTick);
        float walkPos = player.walkAnimation.position(partialTick);
        float legSwing = Mth.cos(walkPos * 0.6662F) * 0.65F * walkSpeed;
        float crouchDrop = player.isCrouching() ? 0.14F : 0.0F;

        poseStack.pushPose();
        // Relative to camera eye
        poseStack.translate(0.0, -player.getEyeHeight() + 0.05 - crouchDrop, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        poseStack.translate(0.0, 0.0, 0.18);

        // Torso box (slightly behind camera so you never clip into your own chest)
        drawTexturedBox(poseStack, vc, packedLight, -0.22F, 0.72F, -0.11F, 0.22F, 1.38F, 0.11F,
                20/64F, 20/64F, 28/64F, 32/64F);

        // Left Leg
        poseStack.pushPose();
        poseStack.translate(-0.11F, 0.72F, 0.0F);
        poseStack.mulPose(Axis.XP.rotation(legSwing));
        drawTexturedBox(poseStack, vc, packedLight, -0.10F, -0.72F, -0.10F, 0.10F, 0.0F, 0.10F,
                20/64F, 52/64F, 24/64F, 64/64F);
        poseStack.popPose();

        // Right Leg
        poseStack.pushPose();
        poseStack.translate(0.11F, 0.72F, 0.0F);
        poseStack.mulPose(Axis.XP.rotation(-legSwing));
        drawTexturedBox(poseStack, vc, packedLight, -0.10F, -0.72F, -0.10F, 0.10F, 0.0F, 0.10F,
                4/64F, 20/64F, 8/64F, 32/64F);
        poseStack.popPose();

        poseStack.popPose();
    }

    private static void drawTexturedBox(PoseStack ps, VertexConsumer vc, int light,
                                        float x0, float y0, float z0, float x1, float y1, float z1,
                                        float u0, float v0, float u1, float v1) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        int ov = OverlayTexture.NO_OVERLAY;
        // Front (+Z)
        vc.vertex(m, x0, y0, z1).color(255,255,255,255).uv(u0, v1).overlayCoords(ov).uv2(light).normal(n, 0,0,1).endVertex();
        vc.vertex(m, x1, y0, z1).color(255,255,255,255).uv(u1, v1).overlayCoords(ov).uv2(light).normal(n, 0,0,1).endVertex();
        vc.vertex(m, x1, y1, z1).color(255,255,255,255).uv(u1, v0).overlayCoords(ov).uv2(light).normal(n, 0,0,1).endVertex();
        vc.vertex(m, x0, y1, z1).color(255,255,255,255).uv(u0, v0).overlayCoords(ov).uv2(light).normal(n, 0,0,1).endVertex();
        // Back (-Z)
        vc.vertex(m, x1, y0, z0).color(255,255,255,255).uv(u0, v1).overlayCoords(ov).uv2(light).normal(n, 0,0,-1).endVertex();
        vc.vertex(m, x0, y0, z0).color(255,255,255,255).uv(u1, v1).overlayCoords(ov).uv2(light).normal(n, 0,0,-1).endVertex();
        vc.vertex(m, x0, y1, z0).color(255,255,255,255).uv(u1, v0).overlayCoords(ov).uv2(light).normal(n, 0,0,-1).endVertex();
        vc.vertex(m, x1, y1, z0).color(255,255,255,255).uv(u0, v0).overlayCoords(ov).uv2(light).normal(n, 0,0,-1).endVertex();
        // Left (-X)
        vc.vertex(m, x0, y0, z0).color(255,255,255,255).uv(u0, v1).overlayCoords(ov).uv2(light).normal(n, -1,0,0).endVertex();
        vc.vertex(m, x0, y0, z1).color(255,255,255,255).uv(u1, v1).overlayCoords(ov).uv2(light).normal(n, -1,0,0).endVertex();
        vc.vertex(m, x0, y1, z1).color(255,255,255,255).uv(u1, v0).overlayCoords(ov).uv2(light).normal(n, -1,0,0).endVertex();
        vc.vertex(m, x0, y1, z0).color(255,255,255,255).uv(u0, v0).overlayCoords(ov).uv2(light).normal(n, -1,0,0).endVertex();
        // Right (+X)
        vc.vertex(m, x1, y0, z1).color(255,255,255,255).uv(u0, v1).overlayCoords(ov).uv2(light).normal(n, 1,0,0).endVertex();
        vc.vertex(m, x1, y0, z0).color(255,255,255,255).uv(u1, v1).overlayCoords(ov).uv2(light).normal(n, 1,0,0).endVertex();
        vc.vertex(m, x1, y1, z0).color(255,255,255,255).uv(u1, v0).overlayCoords(ov).uv2(light).normal(n, 1,0,0).endVertex();
        vc.vertex(m, x1, y1, z1).color(255,255,255,255).uv(u0, v0).overlayCoords(ov).uv2(light).normal(n, 1,0,0).endVertex();
        // Top (+Y)
        vc.vertex(m, x0, y1, z1).color(255,255,255,255).uv(u0, v1).overlayCoords(ov).uv2(light).normal(n, 0,1,0).endVertex();
        vc.vertex(m, x1, y1, z1).color(255,255,255,255).uv(u1, v1).overlayCoords(ov).uv2(light).normal(n, 0,1,0).endVertex();
        vc.vertex(m, x1, y1, z0).color(255,255,255,255).uv(u1, v0).overlayCoords(ov).uv2(light).normal(n, 0,1,0).endVertex();
        vc.vertex(m, x0, y1, z0).color(255,255,255,255).uv(u0, v0).overlayCoords(ov).uv2(light).normal(n, 0,1,0).endVertex();
        // Bottom (-Y)
        vc.vertex(m, x0, y0, z0).color(255,255,255,255).uv(u0, v1).overlayCoords(ov).uv2(light).normal(n, 0,-1,0).endVertex();
        vc.vertex(m, x1, y0, z0).color(255,255,255,255).uv(u1, v1).overlayCoords(ov).uv2(light).normal(n, 0,-1,0).endVertex();
        vc.vertex(m, x1, y0, z1).color(255,255,255,255).uv(u1, v0).overlayCoords(ov).uv2(light).normal(n, 0,-1,0).endVertex();
        vc.vertex(m, x0, y0, z1).color(255,255,255,255).uv(u0, v0).overlayCoords(ov).uv2(light).normal(n, 0,-1,0).endVertex();
    }

    private FirstPersonBodyRenderer() {}
}
