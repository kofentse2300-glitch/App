package com.grandlinefruits.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Pure non-blocky procedural 3D geometry renderer for smooth rubber limbs,
 * shockwave cones, crescent whip ribbons, Nika Star rings, 3D lightning spears,
 * and Gear 5 Hagoromo cloud collars.
 */
public final class SmoothMeshRenderer {
    private SmoothMeshRenderer() {}

    public static void drawSmoothLimbChain(PoseStack ps, Vec3[] points, float rStart, float rEnd,
                                           int radialSegs, int r, int g, int b, int a) {
        if (points.length < 2) return;
        Matrix4f mat = ps.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        Vec3 prevU = null;
        Vec3 prevV = null;
        for (int s = 0; s < points.length - 1; s++) {
            float t0 = (float) s / (points.length - 1);
            float t1 = (float) (s + 1) / (points.length - 1);
            float rad0 = Mth.lerp(t0, rStart, rEnd);
            float rad1 = Mth.lerp(t1, rStart, rEnd);

            Vec3 p0 = points[s];
            Vec3 p1 = points[s + 1];
            Vec3 axis = p1.subtract(p0);
            if (axis.lengthSqr() < 1e-6) continue;
            axis = axis.normalize();

            Vec3 up = Math.abs(axis.y) < 0.92 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 u = axis.cross(up).normalize();
            Vec3 v = axis.cross(u).normalize();
            if (prevU != null && prevU.dot(u) < 0) {
                u = u.scale(-1);
                v = v.scale(-1);
            }
            prevU = u;
            prevV = v;

            for (int i = 0; i < radialSegs; i++) {
                double a0 = (2.0 * Math.PI * i) / radialSegs;
                double a1 = (2.0 * Math.PI * (i + 1)) / radialSegs;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

                Vec3 q00 = p0.add(u.scale(c0 * rad0)).add(v.scale(s0 * rad0));
                Vec3 q01 = p0.add(u.scale(c1 * rad0)).add(v.scale(s1 * rad0));
                Vec3 q10 = p1.add(u.scale(c0 * rad1)).add(v.scale(s1 * rad1));
                Vec3 q11 = p1.add(u.scale(c1 * rad1)).add(v.scale(s1 * rad1));
                // Fix q10 sin
                q10 = p1.add(u.scale(c0 * rad1)).add(v.scale(s0 * rad1));

                float shade = 0.78f + 0.22f * s0;
                int cr = (int) (r * shade), cg = (int) (g * shade), cb = (int) (b * shade);

                vtx(bb, mat, q00, cr, cg, cb, a);
                vtx(bb, mat, q10, cr, cg, cb, a);
                vtx(bb, mat, q11, cr, cg, cb, a);

                vtx(bb, mat, q00, cr, cg, cb, a);
                vtx(bb, mat, q11, cr, cg, cb, a);
                vtx(bb, mat, q01, cr, cg, cb, a);
            }
        }
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static void drawShockwaveCone(PoseStack ps, Vec3 tip, Vec3 dir, float maxRadius, float length,
                                         int segs, int r, int g, int b, int alpha) {
        if (dir.lengthSqr() < 1e-6) return;
        dir = dir.normalize();
        Vec3 up = Math.abs(dir.y) < 0.92 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = dir.cross(up).normalize();
        Vec3 v = dir.cross(u).normalize();

        Matrix4f mat = ps.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        int rings = 5;
        for (int ring = 0; ring < rings; ring++) {
            float t0 = (float) ring / rings;
            float t1 = (float) (ring + 1) / rings;
            float rad0 = (float) Math.sqrt(t0) * maxRadius;
            float rad1 = (float) Math.sqrt(t1) * maxRadius;
            Vec3 c0Pos = tip.subtract(dir.scale(t0 * length));
            Vec3 c1Pos = tip.subtract(dir.scale(t1 * length));
            int a0 = (int) (alpha * (1.0f - t0 * 0.7f));
            int a1 = (int) (alpha * (1.0f - t1));

            for (int i = 0; i < segs; i++) {
                double ang0 = (2.0 * Math.PI * i) / segs;
                double ang1 = (2.0 * Math.PI * (i + 1)) / segs;
                Vec3 p00 = c0Pos.add(u.scale((float) Math.cos(ang0) * rad0)).add(v.scale((float) Math.sin(ang0) * rad0));
                Vec3 p01 = c0Pos.add(u.scale((float) Math.cos(ang1) * rad0)).add(v.scale((float) Math.sin(ang1) * rad0));
                Vec3 p10 = c1Pos.add(u.scale((float) Math.cos(ang0) * rad1)).add(v.scale((float) Math.sin(ang0) * rad1));
                Vec3 p11 = c1Pos.add(u.scale((float) Math.cos(ang1) * rad1)).add(v.scale((float) Math.sin(ang1) * rad1));

                vtx(bb, mat, p00, r, g, b, a0);
                vtx(bb, mat, p10, r, g, b, a1);
                vtx(bb, mat, p11, r, g, b, a1);

                vtx(bb, mat, p00, r, g, b, a0);
                vtx(bb, mat, p11, r, g, b, a1);
                vtx(bb, mat, p01, r, g, b, a0);
            }
        }
        Tesselator.getInstance().end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static void drawSweepingRibbon(PoseStack ps, Vec3 center, Vec3 forward, float radius, float width,
                                          int segs, int r, int g, int b, int alpha) {
        Vec3 fwd = forward.lengthSqr() > 1e-5 ? forward.normalize() : new Vec3(0, 0, 1);
        Vec3 right = fwd.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();

        Matrix4f mat = ps.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < segs; i++) {
            float t0 = (float) i / segs;
            float t1 = (float) (i + 1) / segs;
            double a0 = Mth.lerp(t0, -Math.PI * 0.65, Math.PI * 0.65);
            double a1 = Mth.lerp(t1, -Math.PI * 0.65, Math.PI * 0.65);
            Vec3 d0 = fwd.scale(Math.cos(a0)).add(right.scale(Math.sin(a0)));
            Vec3 d1 = fwd.scale(Math.cos(a1)).add(right.scale(Math.sin(a1)));

            int al0 = (int) (alpha * Math.sin(t0 * Math.PI));
            int al1 = (int) (alpha * Math.sin(t1 * Math.PI));
            Vec3 inner0 = center.add(d0.scale(radius - width));
            Vec3 outer0 = center.add(d0.scale(radius));
            Vec3 inner1 = center.add(d1.scale(radius - width));
            Vec3 outer1 = center.add(d1.scale(radius));

            vtx(bb, mat, inner0, r, g, b, al0 / 2);
            vtx(bb, mat, outer0, r, g, b, al0);
            vtx(bb, mat, outer1, r, g, b, al1);

            vtx(bb, mat, inner0, r, g, b, al0 / 2);
            vtx(bb, mat, outer1, r, g, b, al1);
            vtx(bb, mat, inner1, r, g, b, al1 / 2);
        }
        Tesselator.getInstance().end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static void drawStarRing(PoseStack ps, Vec3 center, Vec3 dir, float radius, int points,
                                    int r, int g, int b, int alpha) {
        Vec3 n = dir.lengthSqr() > 1e-5 ? dir.normalize() : new Vec3(0, 0, 1);
        Vec3 up = Math.abs(n.y) < 0.92 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = n.cross(up).normalize();
        Vec3 v = n.cross(u).normalize();

        Matrix4f mat = ps.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int total = points * 2;
        for (int i = 0; i < total; i++) {
            double a0 = (2.0 * Math.PI * i) / total;
            double a1 = (2.0 * Math.PI * (i + 1)) / total;
            float rad0 = (i % 2 == 0) ? radius : radius * 0.42f;
            float rad1 = ((i + 1) % 2 == 0) ? radius : radius * 0.42f;
            Vec3 p0 = center.add(u.scale((float) Math.cos(a0) * rad0)).add(v.scale((float) Math.sin(a0) * rad0));
            Vec3 p1 = center.add(u.scale((float) Math.cos(a1) * rad1)).add(v.scale((float) Math.sin(a1) * rad1));

            vtx(bb, mat, center, 255, 255, 240, alpha);
            vtx(bb, mat, p0, r, g, b, alpha / 2);
            vtx(bb, mat, p1, r, g, b, alpha / 2);
        }
        Tesselator.getInstance().end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    public static void drawHagoromoCloud(PoseStack ps, float timeSec, float yOffset, float scale) {
        // Floating white cloud halo scarf curving behind shoulders (Gear 5)
        Vec3[] pts = new Vec3[13];
        for (int i = 0; i < pts.length; i++) {
            float t = (float) i / (pts.length - 1);
            double ang = Mth.lerp(t, -Math.PI * 0.85, Math.PI * 0.85);
            double rad = 0.62 * scale;
            double x = Math.sin(ang) * rad;
            double z = Math.cos(ang) * rad * 0.72 + 0.14;
            double y = yOffset + 0.18 * Math.cos(ang * 0.7) + 0.05 * Math.sin(timeSec * 4.5 + i * 0.8);
            pts[i] = new Vec3(x, y, z);
        }
        drawSmoothLimbChain(ps, pts, 0.09f * scale, 0.09f * scale, 10, 250, 248, 255, 215);
    }

    private static void vtx(BufferBuilder bb, Matrix4f mat, Vec3 p, int r, int g, int b, int a) {
        bb.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).endVertex();
    }
}
