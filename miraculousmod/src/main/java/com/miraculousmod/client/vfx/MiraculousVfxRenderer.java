package com.miraculousmod.client.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.miraculousmod.client.ClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Custom smooth non-Minecraft 3D additive VFX renderer.
 * Draws layered luminous ribbons, tapered anime slash arcs, geodesic hexagonal domes,
 * flapping 3D butterflies/ladybugs/feathers, jagged lightning bolts, venom cocoons,
 * claw gashes, and spiraling tornadoes via RenderType.lightning() (POSITION_COLOR quads).
 */
public final class MiraculousVfxRenderer {

    public static void renderAll(PoseStack ps, float partialTick) {
        List<VfxInstance> list = ClientVfxManager.all();
        boolean hasSwing = ClientState.swingActive;
        if (list.isEmpty() && !hasSwing) return;

        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        if (hasSwing && mc.player != null) {
            renderActiveSwingTether(vc, ps, mc.player, partialTick);
        }
        for (VfxInstance v : list) {
            float t = Mth.clamp((v.age + partialTick) / v.maxTicks, 0f, 1f);
            float alpha = (t < 0.15f) ? (t / 0.15f) : (1.0f - (t - 0.15f) / 0.85f);
            alpha = Mth.clamp(alpha, 0f, 1f);
            renderOne(vc, ps, v, t, alpha);
        }

        ps.popPose();
        buf.endBatch(RenderType.lightning());
    }

    private static void renderActiveSwingTether(VertexConsumer vc, PoseStack ps, LocalPlayer player, float pt) {
        Vec3 anchor = ClientState.swingAnchor;
        if (anchor == null) return;
        double px = Mth.lerp(pt, player.xo, player.getX());
        double py = Mth.lerp(pt, player.yo, player.getY()) + 1.24;
        double pz = Mth.lerp(pt, player.zo, player.getZ());
        float yawRad = (float) Math.toRadians(Mth.lerp(pt, player.yRotO, player.getYRot()));
        double handX = px - Math.cos(yawRad) * 0.34;
        double handZ = pz - Math.sin(yawRad) * 0.34;
        int outerCol = ClientState.swingIsBee ? 0xFFE65C : 0xFF1E4D;
        Matrix4f m = ps.last().pose();
        drawBeam(vc, m, handX, py, handZ, anchor.x, anchor.y, anchor.z, 0.088f, outerCol, 0.78f);
        drawBeam(vc, m, handX, py, handZ, anchor.x, anchor.y, anchor.z, 0.032f, 0xFFFFFF, 0.98f);
        ps.pushPose();
        ps.translate(anchor.x, anchor.y, anchor.z);
        float spin = (player.tickCount + pt) * 28f;
        ps.mulPose(Axis.YP.rotationDegrees(spin));
        ps.mulPose(Axis.XP.rotationDegrees(62f));
        drawRing(vc, ps.last().pose(), 16, 0.16f, 0.44f, outerCol, 0.94f);
        drawRing(vc, ps.last().pose(), 12, 0.0f, 0.19f, 0xFFFFFF, 0.96f);
        ps.popPose();
    }

    private static void renderOne(VertexConsumer vc, PoseStack ps, VfxInstance v, float t, float alpha) {
        ps.pushPose();
        ps.translate(v.x, v.y, v.z);

        switch (v.type) {
            case SLASH_ARC -> {
                ps.mulPose(Axis.YP.rotationDegrees((float) -v.dx));
                ps.mulPose(Axis.XP.rotationDegrees((float) v.dy));
                ps.mulPose(Axis.ZP.rotationDegrees((float) v.dz));
                float r = v.scale * (0.72f + 0.36f * easeOut(t));
                float sweepStart = -115f + t * 40f;
                float sweepSpan = 215f;
                drawTaperedArc(vc, ps.last().pose(), 22, r * 0.56f, r, sweepStart, sweepSpan, v.c1, alpha * 0.82f);
                drawTaperedArc(vc, ps.last().pose(), 22, r * 0.78f, r * 0.96f, sweepStart + 8f, sweepSpan - 16f, 0xFFFFFF, alpha * 0.95f);
                drawTaperedArc(vc, ps.last().pose(), 18, r * 0.42f, r * 0.72f, sweepStart - 10f, sweepSpan - 20f, v.c2, alpha * 0.45f);
            }
            case CLAW_GASH -> {
                ps.mulPose(Axis.YP.rotationDegrees((float) -v.dx));
                ps.mulPose(Axis.ZP.rotationDegrees((float) v.dz));
                float r = v.scale * (0.68f + 0.38f * easeOut(t));
                for (int i = -1; i <= 1; i++) {
                    ps.pushPose();
                    ps.translate(0, i * 0.38f, 0);
                    float ri = r * (i == 0 ? 1.0f : 0.84f);
                    drawTaperedArc(vc, ps.last().pose(), 18, ri * 0.76f, ri, -85f, 170f, v.c1, alpha * 0.9f);
                    drawTaperedArc(vc, ps.last().pose(), 18, ri * 0.86f, ri * 0.96f, -75f, 150f, 0xFFFFFF, alpha);
                    ps.popPose();
                }
            }
            case HELIX_RIBBON -> {
                int strands = 3;
                float height = 3.2f + t * 1.4f;
                float baseR = v.scale * (0.75f + 0.25f * Mth.sin(t * Mth.PI));
                for (int s = 0; s < strands; s++) {
                    double offset = s * (Math.PI * 2.0 / strands) + v.dx + t * Math.PI * 3.8;
                    drawHelix(vc, ps.last().pose(), 28, baseR, height, offset, 0.26f, s % 2 == 0 ? v.c1 : v.c2, alpha * 0.8f);
                    drawHelix(vc, ps.last().pose(), 28, baseR, height, offset, 0.09f, 0xFFFFFF, alpha * 0.95f);
                }
            }
            case SHOCKWAVE_RING -> {
                if (Math.abs(v.dz) > 0.1 || Math.abs(v.dx) > 0.1) {
                    ps.mulPose(Axis.YP.rotationDegrees((float) -v.dx));
                    ps.mulPose(Axis.XP.rotationDegrees((float) v.dz));
                }
                float r = v.scale * easeOut(t);
                float thick = Math.max(0.12f, v.scale * 0.16f * (1f - t * 0.65f));
                Matrix4f m = ps.last().pose();
                drawRing(vc, m, 32, Math.max(0f, r - thick), r, v.c1, alpha * 0.85f);
                drawRing(vc, m, 32, Math.max(0f, r - thick * 0.35f), r, 0xFFFFFF, alpha * 0.95f);
                drawRing(vc, m, 24, Math.max(0f, r * 0.65f - thick * 0.5f), r * 0.65f, v.c2, alpha * 0.45f);
            }
            case HEX_DOME -> {
                float r = v.scale * (t < 0.08f ? easeOut(t / 0.08f) : 1.0f);
                float a = (t < 0.9f ? 1.0f : (1f - t) / 0.1f) * 0.48f;
                ps.mulPose(Axis.YP.rotationDegrees(t * 95f));
                drawGeodesicDome(vc, ps.last().pose(), r, v.c1, v.c2, a);
            }
            case HEX_COCOON -> {
                float r = v.scale * 0.68f;
                float a = (t < 0.90f ? 0.80f : ((1f - t) / 0.10f) * 0.80f);
                ps.translate(0, v.scale * 0.68f, 0);
                float spin = t * 420f;
                for (int i = -1; i <= 1; i++) {
                    ps.pushPose();
                    ps.translate(0, i * v.scale * 0.42f, 0);
                    ps.mulPose(Axis.YP.rotationDegrees(spin * (i == 0 ? -1.2f : 1.0f)));
                    ps.mulPose(Axis.XP.rotationDegrees(i * 18f));
                    drawRing(vc, ps.last().pose(), 6, r * 0.90f, r * 1.08f, v.c1, a);
                    drawRing(vc, ps.last().pose(), 6, r * 0.96f, r * 1.02f, 0xFFFFFF, a);
                    ps.popPose();
                }
            }
            case TETHER_LINE -> {
                ps.popPose();
                drawBeam(vc, ps.last().pose(), v.x, v.y, v.z, v.dx, v.dy, v.dz, v.scale * 1.9f, v.c1, alpha * 0.75f);
                drawBeam(vc, ps.last().pose(), v.x, v.y, v.z, v.dx, v.dy, v.dz, v.scale * 0.65f, 0xFFFFFF, alpha);
                return;
            }
            case LIGHTNING_BOLT -> {
                ps.popPose();
                drawLightning(vc, ps.last().pose(), v.x, v.y, v.z, v.dx, v.dy, v.dz, v.scale, v.c1, alpha, v.seed);
                return;
            }
            case SWARM_BUTTERFLY, SWARM_LADYBUG, SWARM_FEATHER -> {
                int count = (int) Mth.clamp(8 + v.scale * 3.5f, 10, 32);
                Matrix4f m = ps.last().pose();
                for (int i = 0; i < count; i++) {
                    float h1 = hash(v.seed + i * 31L);
                    float h2 = hash(v.seed + i * 97L);
                    float h3 = hash(v.seed + i * 193L);
                    double ang = h1 * Math.PI * 2.0 + t * (2.6 + h2 * 3.2);
                    double rad = v.scale * (0.25 + h3 * 0.85) * (0.35 + 0.65 * easeOut(t));
                    float px = (float) (Math.cos(ang) * rad);
                    float pz = (float) (Math.sin(ang) * rad);
                    float py = (float) ((h2 - 0.35) * v.scale * 0.9 + t * (v.scale * 0.55));
                    float flap = Mth.sin((t * 28f + h1 * 12f)) * 0.85f;
                    float sz = 0.24f + h3 * 0.22f;
                    if (v.type == com.miraculousmod.core.VfxType.SWARM_FEATHER) {
                        drawFeather(vc, m, px, py, pz, sz * 1.4f, v.c1, v.c2, alpha * 0.92f);
                    } else {
                        drawButterfly(vc, m, px, py, pz, sz, flap, v.c1, v.c2, alpha * 0.92f);
                    }
                }
            }
            case ENERGY_ORB -> {
                float r = v.scale * (0.55f + 0.45f * Mth.sin(t * Mth.PI));
                ps.mulPose(Axis.YP.rotationDegrees(t * 280f));
                Matrix4f m = ps.last().pose();
                drawGeodesicDome(vc, m, r, v.c1, v.c2, alpha * 0.65f);
                ps.mulPose(Axis.XP.rotationDegrees(180f));
                drawGeodesicDome(vc, ps.last().pose(), r, v.c1, v.c2, alpha * 0.65f);
                // Twin slanted orbiting halo rings
                ps.mulPose(Axis.XP.rotationDegrees(52f + t * 220f));
                drawRing(vc, ps.last().pose(), 20, r * 1.15f, r * 1.38f, 0xFFFFFF, alpha * 0.9f);
                ps.mulPose(Axis.ZP.rotationDegrees(110f));
                drawRing(vc, ps.last().pose(), 20, r * 1.05f, r * 1.28f, v.c1, alpha * 0.85f);
            }
            case TORNADO_VORTEX -> {
                float h = v.scale * 2.1f;
                for (int i = 0; i < 6; i++) {
                    float f = i / 5.0f;
                    ps.pushPose();
                    ps.translate(0, f * h, 0);
                    ps.mulPose(Axis.YP.rotationDegrees(t * 420f + i * 55f));
                    float rr = v.scale * (0.35f + f * 0.95f);
                    drawRing(vc, ps.last().pose(), 20, rr * 0.76f, rr, i % 2 == 0 ? v.c1 : v.c2, alpha * 0.72f);
                    ps.popPose();
                }
                drawHelix(vc, ps.last().pose(), 24, v.scale * 0.85f, h, t * 14f, 0.25f, 0xFFFFFF, alpha * 0.75f);
            }
            case ENERGY_PILLAR -> {
                float r = v.scale * (1.0f - t * 0.55f);
                float h = 8.5f + t * 3.0f;
                drawCylinder(vc, ps.last().pose(), 16, r, h, v.c1, alpha * 0.62f);
                drawCylinder(vc, ps.last().pose(), 12, r * 0.42f, h, 0xFFFFFF, alpha * 0.92f);
                drawRing(vc, ps.last().pose(), 24, r * 0.8f, r * 2.2f * easeOut(t), v.c2, alpha * 0.8f);
            }
            case AFTERIMAGE -> {
                ps.mulPose(Axis.YP.rotationDegrees((float) -v.dx));
                drawSilhouette(vc, ps.last().pose(), v.scale, v.c1, v.c2, alpha * 0.65f);
            }
            case SPIN_DISC -> {
                ps.mulPose(Axis.YP.rotationDegrees((float) -v.dx));
                ps.mulPose(Axis.XP.rotationDegrees(90f + (float) v.dy));
                ps.mulPose(Axis.YP.rotationDegrees(t * 540f));
                Matrix4f m = ps.last().pose();
                drawRing(vc, m, 24, 0.1f, v.scale, v.c1, alpha * 0.45f);
                drawRing(vc, m, 24, v.scale * 0.78f, v.scale, 0xFFFFFF, alpha * 0.9f);
                drawRing(vc, m, 6, v.scale * 0.42f, v.scale * 0.6f, v.c2, alpha * 0.75f);
            }
        }

        ps.popPose();
    }

    public static void drawRing(VertexConsumer vc, Matrix4f m, int segs, float rIn, float rOut, int rgb, float a) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, ai = clampByte(a * 255f);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            quad(vc, m,
                c0 * rIn, 0, s0 * rIn,
                c0 * rOut, 0, s0 * rOut,
                c1 * rOut, 0, s1 * rOut,
                c1 * rIn, 0, s1 * rIn,
                r, g, b, ai);
        }
    }

    private static void drawTaperedArc(VertexConsumer vc, Matrix4f m, int segs, float rIn, float rOut, float startDeg, float spanDeg, int rgb, float a) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / segs;
            float f1 = (float) (i + 1) / segs;
            float w0 = Mth.sin(f0 * Mth.PI);
            float w1 = Mth.sin(f1 * Mth.PI);
            float ri0 = Mth.lerp(w0, rOut, rIn);
            float ri1 = Mth.lerp(w1, rOut, rIn);
            float ang0 = (float) Math.toRadians(startDeg + spanDeg * f0);
            float ang1 = (float) Math.toRadians(startDeg + spanDeg * f1);
            int a0 = clampByte(a * w0 * 255f);
            int a1 = clampByte(a * w1 * 255f);
            vc.vertex(m, Mth.sin(ang0) * ri0, 0, Mth.cos(ang0) * ri0).color(r, g, b, 0).endVertex();
            vc.vertex(m, Mth.sin(ang0) * rOut, 0, Mth.cos(ang0) * rOut).color(r, g, b, a0).endVertex();
            vc.vertex(m, Mth.sin(ang1) * rOut, 0, Mth.cos(ang1) * rOut).color(r, g, b, a1).endVertex();
            vc.vertex(m, Mth.sin(ang1) * ri1, 0, Mth.cos(ang1) * ri1).color(r, g, b, 0).endVertex();
        }
    }

    private static void drawHelix(VertexConsumer vc, Matrix4f m, int segs, float radius, float height, double phase, float halfW, int rgb, float a) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / segs, f1 = (float) (i + 1) / segs;
            double ang0 = phase + f0 * Math.PI * 5.0;
            double ang1 = phase + f1 * Math.PI * 5.0;
            float r0 = radius * (1.0f - f0 * 0.25f);
            float r1 = radius * (1.0f - f1 * 0.25f);
            float x0 = (float) (Math.cos(ang0) * r0), z0 = (float) (Math.sin(ang0) * r0), y0 = f0 * height;
            float x1 = (float) (Math.cos(ang1) * r1), z1 = (float) (Math.sin(ang1) * r1), y1 = f1 * height;
            int a0 = clampByte(a * Mth.sin(f0 * Mth.PI) * 255f);
            int a1 = clampByte(a * Mth.sin(f1 * Mth.PI) * 255f);
            vc.vertex(m, x0, y0 - halfW, z0).color(r, g, b, a0).endVertex();
            vc.vertex(m, x0, y0 + halfW, z0).color(r, g, b, a0).endVertex();
            vc.vertex(m, x1, y1 + halfW, z1).color(r, g, b, a1).endVertex();
            vc.vertex(m, x1, y1 - halfW, z1).color(r, g, b, a1).endVertex();
        }
    }

    private static void drawGeodesicDome(VertexConsumer vc, Matrix4f m, float radius, int c1, int c2, float a) {
        int stacks = 5, slices = 12;
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int ai = clampByte(a * 255f);
        for (int st = 0; st < stacks; st++) {
            float p0 = (float) (st * Math.PI * 0.5 / stacks);
            float p1 = (float) ((st + 1) * Math.PI * 0.5 / stacks);
            float y0 = Mth.sin(p0) * radius, y1 = Mth.sin(p1) * radius;
            float cr0 = Mth.cos(p0) * radius, cr1 = Mth.cos(p1) * radius;
            for (int sl = 0; sl < slices; sl++) {
                float t0 = (float) (sl * Math.PI * 2.0 / slices);
                float t1 = (float) ((sl + 1) * Math.PI * 2.0 / slices);
                boolean alt = ((st + sl) & 1) == 0;
                int cr = alt ? r1 : r2, cg = alt ? g1 : g2, cb = alt ? b1 : b2;
                int fa = alt ? ai : (int) (ai * 0.52f);
                quad(vc, m,
                    Mth.cos(t0) * cr0, y0, Mth.sin(t0) * cr0,
                    Mth.cos(t1) * cr0, y0, Mth.sin(t1) * cr0,
                    Mth.cos(t1) * cr1, y1, Mth.sin(t1) * cr1,
                    Mth.cos(t0) * cr1, y1, Mth.sin(t0) * cr1,
                    cr, cg, cb, fa);
            }
        }
    }

    private static void drawCylinder(VertexConsumer vc, Matrix4f m, int segs, float r, float h, int rgb, float a) {
        int cr = (rgb >> 16) & 0xFF, cg = (rgb >> 8) & 0xFF, cb = rgb & 0xFF, ai = clampByte(a * 255f);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r;
            float x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
            vc.vertex(m, x0, 0, z0).color(cr, cg, cb, ai).endVertex();
            vc.vertex(m, x1, 0, z1).color(cr, cg, cb, ai).endVertex();
            vc.vertex(m, x1, h, z1).color(cr, cg, cb, 0).endVertex();
            vc.vertex(m, x0, h, z0).color(cr, cg, cb, 0).endVertex();
        }
    }

    private static void drawBeam(VertexConsumer vc, Matrix4f m, double x0, double y0, double z0,
                                 double x1, double y1, double z1, float halfW, int rgb, float a) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF, ai = clampByte(a * 255f);
        // Crossed twin quads so beam is lush from every viewing angle
        quad(vc, m, (float)x0, (float)y0 - halfW, (float)z0, (float)x0, (float)y0 + halfW, (float)z0,
            (float)x1, (float)y1 + halfW, (float)z1, (float)x1, (float)y1 - halfW, (float)z1, r, g, b, ai);
        quad(vc, m, (float)x0 - halfW, (float)y0, (float)z0, (float)x0 + halfW, (float)y0, (float)z0,
            (float)x1 + halfW, (float)y1, (float)z1, (float)x1 - halfW, (float)y1, (float)z1, r, g, b, ai);
    }

    private static void drawLightning(VertexConsumer vc, Matrix4f m, double x0, double y0, double z0,
                                      double x1, double y1, double z1, float w, int rgb, float a, long seed) {
        int segs = 9;
        double px = x0, py = y0, pz = z0;
        for (int i = 1; i <= segs; i++) {
            float f = (float) i / segs;
            double nx = Mth.lerp(f, x0, x1);
            double ny = Mth.lerp(f, y0, y1);
            double nz = Mth.lerp(f, z0, z1);
            if (i < segs) {
                nx += (hash(seed + i * 17L) - 0.5) * 1.1;
                ny += (hash(seed + i * 43L) - 0.5) * 0.6;
                nz += (hash(seed + i * 79L) - 0.5) * 1.1;
            }
            drawBeam(vc, m, px, py, pz, nx, ny, nz, w * 1.5f, rgb, a * 0.78f);
            drawBeam(vc, m, px, py, pz, nx, ny, nz, w * 0.5f, 0xFFFFFF, a);
            px = nx; py = ny; pz = nz;
        }
    }

    public static void drawButterfly(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz,
                                     float sz, float flap, int c1, int c2, float a) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF, ai = clampByte(a * 255f);
        float wy = Mth.sin(flap) * sz * 0.85f;
        float wx = Mth.cos(flap) * sz;
        // Left & right angled diamond wings
        quad(vc, m, cx, cy, cz, cx - wx, cy + wy, cz + sz * 0.45f, cx - wx * 0.85f, cy + wy * 0.7f, cz - sz * 0.55f, cx, cy, cz - sz * 0.25f, r1, g1, b1, ai);
        quad(vc, m, cx, cy, cz, cx + wx, cy + wy, cz + sz * 0.45f, cx + wx * 0.85f, cy + wy * 0.7f, cz - sz * 0.55f, cx, cy, cz - sz * 0.25f, r1, g1, b1, ai);
    }

    public static void drawFeather(VertexConsumer vc, Matrix4f m, float cx, float cy, float cz,
                                   float sz, int c1, int c2, float a) {
        int r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF, ai = clampByte(a * 255f);
        int r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        quad(vc, m, cx, cy - sz * 0.1f, cz - sz, cx - sz * 0.35f, cy, cz, cx, cy + sz * 0.1f, cz + sz * 0.9f, cx + sz * 0.35f, cy, cz, r1, g1, b1, ai);
        quad(vc, m, cx, cy, cz + sz * 0.2f, cx - sz * 0.18f, cy + 0.04f, cz + sz * 0.5f, cx, cy, cz + sz * 0.75f, cx + sz * 0.18f, cy + 0.04f, cz + sz * 0.5f, r2, g2, b2, ai);
    }

    public static void drawSilhouette(VertexConsumer vc, Matrix4f m, float sc, int c1, int c2, float a) {
        int r = (c1 >> 16) & 0xFF, g = (c1 >> 8) & 0xFF, b = c1 & 0xFF, ai = clampByte(a * 255f);
        // Glowing stylized standing mirage pillar figure + floating halo ring
        drawCylinder(vc, m, 10, 0.28f * sc, 1.45f * sc, c1, a * 0.7f);
        drawRing(vc, m, 16, 0.18f * sc, 0.45f * sc, c2, a * 0.9f);
        quad(vc, m, -0.22f * sc, 1.45f * sc, 0, 0.22f * sc, 1.45f * sc, 0, 0.18f * sc, 1.88f * sc, 0, -0.18f * sc, 1.88f * sc, 0, r, g, b, ai);
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             int r, int g, int b, int a) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).endVertex();
    }

    private static float easeOut(float t) {
        float u = 1f - t;
        return 1f - u * u * u;
    }

    private static float hash(long s) {
        s = (s ^ 61) ^ (s >>> 16);
        s *= 9;
        s = s ^ (s >>> 4);
        s *= 0x27d4eb2d;
        s = s ^ (s >>> 15);
        return (s & 0xFFFFFF) / (float) 0x1000000;
    }

    private static int clampByte(float v) {
        return Mth.clamp((int) v, 0, 255);
    }
}
