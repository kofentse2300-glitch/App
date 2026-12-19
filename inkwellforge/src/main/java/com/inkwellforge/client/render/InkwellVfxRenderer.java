package com.inkwellforge.client.render;

import com.inkwellforge.InkwellForgeMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Renders hand-drawn 1930s cel-shaded 3D cartoon VFX meshes (starbursts, shockwave rings,
 * billowing smoke spheres, laser beams, golden aura crowns, and spectral fists) at full
 * brightness with zero back-face culling.
 */
public final class InkwellVfxRenderer {
    public static final ResourceLocation WHITE =
            new ResourceLocation(InkwellForgeMod.MOD_ID, "textures/backdrop/white.png");

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        List<InkwellVfxManager.VfxInstance> list = InkwellVfxManager.getActive();
        if (list.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        Vec3 camPos = event.getCamera().getPosition();
        float pt = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(WHITE));

        for (InkwellVfxManager.VfxInstance v : list) {
            float t = Math.min(1.0f, (v.age + pt) / v.maxTicks);
            int r = (v.colorHex >> 16) & 0xFF;
            int g = (v.colorHex >> 8) & 0xFF;
            int b = v.colorHex & 0xFF;
            int alpha = (int) (255 * Math.max(0.0f, 1.0f - t * t));

            pose.pushPose();
            pose.translate(v.x - camPos.x, v.y - camPos.y, v.z - camPos.z);

            switch (v.kind) {
                case MUZZLE_STAR -> {
                    float sz = v.scale * (0.65f + (float) Math.sin(t * Math.PI) * 0.75f);
                    pose.mulPose(Axis.ZP.rotationDegrees(t * 95.0f));
                    drawStarburst(vc, pose, sz * 1.18f, 8, 26, 14, 18, alpha);
                    drawStarburst(vc, pose, sz, 8, r, g, b, alpha);
                    drawStarburst(vc, pose, sz * 0.56f, 8, 255, 252, 232, alpha);
                }
                case HIT_POP -> {
                    float sz = v.scale * (0.45f + t * 1.35f);
                    drawRing(vc, pose, sz * 0.92f, sz * 1.12f, r, g, b, alpha, 16);
                    pose.mulPose(Axis.ZP.rotationDegrees(30.0f + t * 80.0f));
                    drawStarburst(vc, pose, sz * 0.95f, 6, 255, 248, 200, alpha);
                }
                case PARRY_BURST -> {
                    float rad = v.scale * (0.5f + t * 3.1f);
                    drawRing(vc, pose, rad * 0.86f, rad * 1.10f, 22, 12, 18, alpha, 24);
                    drawRing(vc, pose, rad * 0.90f, rad * 1.06f, 255, 92, 225, alpha, 24);
                    drawRing(vc, pose, rad * 0.52f, rad * 0.64f, 255, 248, 220, alpha, 20);
                    pose.mulPose(Axis.ZP.rotationDegrees(t * 140.0f));
                    drawStarburst(vc, pose, v.scale * (1.8f - t * 0.9f), 4, 255, 110, 235, alpha);
                    drawStarburst(vc, pose, v.scale * (1.1f - t * 0.5f), 4, 255, 255, 255, alpha);
                }
                case DASH_PUFF -> {
                    for (int i = 0; i < 4; i++) {
                        float ang = i * 1.57f + t * 0.8f;
                        float dist = t * 0.9f * v.scale;
                        float pr = v.scale * (0.42f - t * 0.25f) * (i % 2 == 0 ? 1.15f : 0.85f);
                        pose.pushPose();
                        pose.translate(Math.cos(ang) * dist, Math.sin(ang) * dist * 0.5 + t * 0.35, -0.15 * i);
                        drawSphere(vc, pose, pr * 1.16f, 24, 14, 18, alpha, 6, 8);
                        drawSphere(vc, pose, pr, 252, 246, 232, alpha, 6, 8);
                        pose.popPose();
                    }
                }
                case EXPLOSION_DOME -> {
                    float rad = v.scale * (0.35f + (float) Math.sin(t * Math.PI * 0.7) * 1.45f);
                    drawRing(vc, pose, rad * 1.02f, rad * 1.18f, 22, 12, 16, alpha, 20);
                    drawSphere(vc, pose, rad, r, g, b, (int) (alpha * 0.9f), 7, 10);
                    drawSphere(vc, pose, rad * 0.65f, 255, 248, 210, alpha, 6, 8);
                }
                case TELEGRAPH_RING -> {
                    // Shrinking warning ring BEFORE boss attacks so players read every move!
                    float rad = v.scale * (2.2f - t * 1.75f);
                    int a = (int) (235 * (0.4f + 0.6f * t));
                    drawRing(vc, pose, rad, rad + 0.22f, 22, 12, 16, a, 20);
                    drawRing(vc, pose, rad + 0.04f, rad + 0.18f, r, g, b, a, 20);
                    pose.mulPose(Axis.ZP.rotationDegrees(-t * 180.0f));
                    drawStarburst(vc, pose, v.scale * (0.55f + t * 0.45f), 4, 255, 250, 215, a);
                }
                case SUPER_BEAM -> {
                    // Giant horizontal cyan/white sweeping laser cylinder + helical rings!
                    float dirX = v.dx >= 0 ? 1.0f : -1.0f;
                    float length = 24.0f;
                    float thickness = v.scale * (0.9f + (float) Math.sin(t * Math.PI) * 1.1f);
                    pose.pushPose();
                    pose.translate(dirX * length * 0.5f, 0, 0);
                    drawBeamBox(vc, pose, length, thickness * 1.24f, 24, 16, 22, (int) (alpha * 0.85f));
                    drawBeamBox(vc, pose, length, thickness, r, g, b, alpha);
                    drawBeamBox(vc, pose, length, thickness * 0.52f, 255, 255, 255, alpha);
                    pose.popPose();
                    for (int i = 0; i < 6; i++) {
                        float rx = dirX * (2.0f + i * 3.6f + (t * 8.0f) % 3.6f);
                        pose.pushPose();
                        pose.translate(rx, 0, 0);
                        pose.mulPose(Axis.YP.rotationDegrees(90.0f));
                        drawRing(vc, pose, thickness * 1.1f, thickness * 1.45f, 255, 255, 255, alpha, 16);
                        pose.popPose();
                    }
                }
                case SUPER_AURA -> {
                    float pulse = 1.0f + (float) Math.sin(t * 26.0f) * 0.14f;
                    drawRing(vc, pose, 1.35f * pulse, 1.62f * pulse, 255, 212, 82, (int) (210 * (1.0f - t * 0.4f)), 24);
                    for (int i = 0; i < 5; i++) {
                        float ang = t * 14.0f + i * 1.256f;
                        pose.pushPose();
                        pose.translate(Math.cos(ang) * 1.6f, Math.sin(ang) * 0.8f + 0.9f, Math.sin(ang) * 0.4f);
                        drawStarburst(vc, pose, 0.42f, 4, 255, 232, 128, 240);
                        pose.popPose();
                    }
                }
                case SUPER_PHANTOM -> {
                    // Massive spectral cartoon fist/phantom slam!
                    float slamY = (1.0f - Math.min(1.0f, t * 2.2f)) * 5.0f;
                    float rad = v.scale * (1.1f + t * 1.8f);
                    pose.translate(0, slamY, 0);
                    drawSphere(vc, pose, rad * 1.15f, 24, 14, 18, alpha, 7, 10);
                    drawSphere(vc, pose, rad, 255, 240, 180, alpha, 7, 10);
                    drawRing(vc, pose, rad * 1.1f, rad * 1.48f, 255, 92, 225, alpha, 24);
                    drawStarburst(vc, pose, rad * 1.9f, 8, 255, 255, 230, alpha);
                }
                case PHASE_BURST -> {
                    float rad = v.scale * (0.8f + t * 5.4f);
                    drawRing(vc, pose, rad * 0.88f, rad * 1.06f, r, g, b, alpha, 28);
                    drawRing(vc, pose, rad * 0.56f, rad * 0.68f, 255, 248, 210, alpha, 24);
                    pose.mulPose(Axis.ZP.rotationDegrees(t * 90.0f));
                    drawStarburst(vc, pose, rad * 0.9f, 12, r, g, b, (int) (alpha * 0.72f));
                }
                case KO_CASCADE -> {
                    for (int i = 0; i < 6; i++) {
                        float ang = i * 1.047f + t * 1.4f;
                        float dist = t * 5.5f * v.scale;
                        pose.pushPose();
                        pose.translate(Math.cos(ang) * dist, Math.sin(ang) * dist, 0.2f);
                        pose.mulPose(Axis.ZP.rotationDegrees(t * 240.0f + i * 35));
                        drawStarburst(vc, pose, v.scale * (1.2f - t * 0.4f), 5, 255, 212, 82, alpha);
                        drawStarburst(vc, pose, v.scale * (0.6f - t * 0.2f), 5, 255, 255, 240, alpha);
                        pose.popPose();
                    }
                    drawRing(vc, pose, t * 7.0f, t * 7.0f + 0.5f, 255, 240, 178, alpha, 32);
                }
            }
            pose.popPose();
        }
        buffers.endBatch();
    }

    public static void drawSphere(VertexConsumer vc, PoseStack pose, float radius,
                                  int r, int g, int b, int a, int stacks, int slices) {
        if (radius <= 0.001f || a <= 2) return;
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int i = 0; i < stacks; i++) {
            float phi1 = (float) (Math.PI * i / stacks);
            float phi2 = (float) (Math.PI * (i + 1) / stacks);
            // Crisp 2-tone cel shading ramp!
            float shade = i < stacks / 2 ? 1.0f : 0.76f;
            int sr = Math.min(255, Math.round(r * shade));
            int sg = Math.min(255, Math.round(g * shade));
            int sb = Math.min(255, Math.round(b * shade));
            for (int j = 0; j < slices; j++) {
                float t1 = (float) (2.0 * Math.PI * j / slices);
                float t2 = (float) (2.0 * Math.PI * (j + 1) / slices);
                float x1 = (float) (Math.sin(phi1) * Math.cos(t1)), y1 = (float) Math.cos(phi1), z1 = (float) (Math.sin(phi1) * Math.sin(t1));
                float x2 = (float) (Math.sin(phi1) * Math.cos(t2)), y2 = (float) Math.cos(phi1), z2 = (float) (Math.sin(phi1) * Math.sin(t2));
                float x3 = (float) (Math.sin(phi2) * Math.cos(t2)), y3 = (float) Math.cos(phi2), z3 = (float) (Math.sin(phi2) * Math.sin(t2));
                float x4 = (float) (Math.sin(phi2) * Math.cos(t1)), y4 = (float) Math.cos(phi2), z4 = (float) (Math.sin(phi2) * Math.sin(t1));
                // Outward-facing CCW winding (and entityTranslucent has NO_CULL too!)
                emit(vc, m, n, x4 * radius, y4 * radius, z4 * radius, sr, sg, sb, a);
                emit(vc, m, n, x3 * radius, y3 * radius, z3 * radius, sr, sg, sb, a);
                emit(vc, m, n, x2 * radius, y2 * radius, z2 * radius, sr, sg, sb, a);
                emit(vc, m, n, x1 * radius, y1 * radius, z1 * radius, sr, sg, sb, a);
            }
        }
    }

    public static void drawRing(VertexConsumer vc, PoseStack pose, float rIn, float rOut,
                                int r, int g, int b, int a, int segs) {
        if (a <= 2) return;
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int i = 0; i < segs; i++) {
            float a1 = (float) (2.0 * Math.PI * i / segs);
            float a2 = (float) (2.0 * Math.PI * (i + 1) / segs);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
            emit(vc, m, n, c1 * rIn, s1 * rIn, 0, r, g, b, a);
            emit(vc, m, n, c1 * rOut, s1 * rOut, 0, r, g, b, a);
            emit(vc, m, n, c2 * rOut, s2 * rOut, 0, r, g, b, a);
            emit(vc, m, n, c2 * rIn, s2 * rIn, 0, r, g, b, a);
        }
    }

    public static void drawStarburst(VertexConsumer vc, PoseStack pose, float radius, int points,
                                     int r, int g, int b, int a) {
        if (radius <= 0.01f || a <= 2) return;
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float inner = radius * 0.34f;
        for (int i = 0; i < points; i++) {
            float aTip = (float) (2.0 * Math.PI * i / points);
            float aL = aTip - (float) (Math.PI / points);
            float aR = aTip + (float) (Math.PI / points);
            emit(vc, m, n, 0, 0, 0, r, g, b, a);
            emit(vc, m, n, (float) Math.cos(aL) * inner, (float) Math.sin(aL) * inner, 0, r, g, b, a);
            emit(vc, m, n, (float) Math.cos(aTip) * radius, (float) Math.sin(aTip) * radius, 0, r, g, b, a);
            emit(vc, m, n, (float) Math.cos(aR) * inner, (float) Math.sin(aR) * inner, 0, r, g, b, a);
        }
    }

    private static void drawBeamBox(VertexConsumer vc, PoseStack pose, float len, float h,
                                    int r, int g, int b, int a) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float hx = len * 0.5f, hy = h * 0.5f, hz = h * 0.5f;
        // Front (+Z), Top (+Y), Bottom (-Y) faces for rich 3D beam volume
        emit(vc, m, n, -hx, -hy, hz, r, g, b, a);
        emit(vc, m, n, hx, -hy, hz, r, g, b, a);
        emit(vc, m, n, hx, hy, hz, r, g, b, a);
        emit(vc, m, n, -hx, hy, hz, r, g, b, a);
        emit(vc, m, n, -hx, hy, hz, r, g, b, a);
        emit(vc, m, n, hx, hy, hz, r, g, b, a);
        emit(vc, m, n, hx, hy, -hz, r, g, b, a);
        emit(vc, m, n, -hx, hy, -hz, r, g, b, a);
        emit(vc, m, n, -hx, -hy, -hz, r, g, b, a);
        emit(vc, m, n, hx, -hy, -hz, r, g, b, a);
        emit(vc, m, n, hx, -hy, hz, r, g, b, a);
        emit(vc, m, n, -hx, -hy, hz, r, g, b, a);
    }

    public static void emit(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z,
                            int r, int g, int b, int a) {
        vc.vertex(m, x, y, z)
                .color(r, g, b, a)
                .uv(0.5f, 0.5f)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0)
                .normal(n, 0, 0, 1)
                .endVertex();
    }

    private InkwellVfxRenderer() {}
}
