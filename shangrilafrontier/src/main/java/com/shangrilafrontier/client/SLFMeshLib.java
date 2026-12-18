package com.shangrilafrontier.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class SLFMeshLib {
    public static void quadEntity(VertexConsumer vc, PoseStack ps,
                                  float x1, float y1, float z1,
                                  float x2, float y2, float z2,
                                  float x3, float y3, float z3,
                                  float x4, float y4, float z4,
                                  float nx, float ny, float nz,
                                  int argb, int light, int overlay) {
        Matrix4f m = ps.last().pose();
        Matrix3f nm = ps.last().normal();
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        float shade = 0.72f + 0.28f * Math.max(-1f, Math.min(1f, ny * 0.65f + nx * 0.22f + nz * 0.13f));
        int sr = Math.min(255, (int) (r * shade));
        int sg = Math.min(255, (int) (g * shade));
        int sb = Math.min(255, (int) (b * shade));
        vc.vertex(m, x1, y1, z1).color(sr, sg, sb, a).uv(0f, 0f).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(sr, sg, sb, a).uv(1f, 0f).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(sr, sg, sb, a).uv(1f, 1f).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(sr, sg, sb, a).uv(0f, 1f).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
    }

    public static void ellipsoid(VertexConsumer vc, PoseStack ps,
                                 float cx, float cy, float cz,
                                 float rx, float ry, float rz,
                                 int stacks, int slices, int argb, int light, int overlay) {
        for (int i = 0; i < stacks; i++) {
            double phi0 = Math.PI * (-0.5 + (double) i / stacks);
            double phi1 = Math.PI * (-0.5 + (double) (i + 1) / stacks);
            float y0 = (float) Math.sin(phi0);
            float y1 = (float) Math.sin(phi1);
            float r0 = (float) Math.cos(phi0);
            float r1 = (float) Math.cos(phi1);
            for (int j = 0; j < slices; j++) {
                double th0 = 2.0 * Math.PI * j / slices;
                double th1 = 2.0 * Math.PI * (j + 1) / slices;
                float c0 = (float) Math.cos(th0), s0 = (float) Math.sin(th0);
                float c1 = (float) Math.cos(th1), s1 = (float) Math.sin(th1);
                float x1 = cx + rx * r0 * c0, z1 = cz + rz * r0 * s0;
                float x2 = cx + rx * r0 * c1, z2 = cz + rz * r0 * s1;
                float x3 = cx + rx * r1 * c1, z3 = cz + rz * r1 * s1;
                float x4 = cx + rx * r1 * c0, z4 = cz + rz * r1 * s0;
                float ny = (y0 + y1) * 0.5f;
                float nx = ((c0 + c1) * 0.5f) * ((r0 + r1) * 0.5f);
                float nz = ((s0 + s1) * 0.5f) * ((r0 + r1) * 0.5f);
                quadEntity(vc, ps, x1, cy + ry * y0, z1, x2, cy + ry * y0, z2, x3, cy + ry * y1, z3, x4, cy + ry * y1, z4, nx, ny, nz, argb, light, overlay);
            }
        }
    }

    public static void taperedTube(VertexConsumer vc, PoseStack ps,
                                   Vector3f p0, Vector3f p1,
                                   float r0, float r1, int sides,
                                   int argb, int light, int overlay) {
        Vector3f dir = new Vector3f(p1).sub(p0);
        if (dir.lengthSquared() < 1e-6f) return;
        dir.normalize();
        Vector3f up = Math.abs(dir.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        Vector3f u = new Vector3f(dir).cross(up).normalize();
        Vector3f v = new Vector3f(dir).cross(u).normalize();
        for (int i = 0; i < sides; i++) {
            double a0 = 2.0 * Math.PI * i / sides;
            double a1 = 2.0 * Math.PI * (i + 1) / sides;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float ox0 = u.x * c0 + v.x * s0, oy0 = u.y * c0 + v.y * s0, oz0 = u.z * c0 + v.z * s0;
            float ox1 = u.x * c1 + v.x * s1, oy1 = u.y * c1 + v.y * s1, oz1 = u.z * c1 + v.z * s1;
            float nx = (ox0 + ox1) * 0.5f, ny = (oy0 + oy1) * 0.5f, nz = (oz0 + oz1) * 0.5f;
            quadEntity(vc, ps,
                p0.x + ox0 * r0, p0.y + oy0 * r0, p0.z + oz0 * r0,
                p0.x + ox1 * r0, p0.y + oy1 * r0, p0.z + oz1 * r0,
                p1.x + ox1 * r1, p1.y + oy1 * r1, p1.z + oz1 * r1,
                p1.x + ox0 * r1, p1.y + oy0 * r1, p1.z + oz0 * r1,
                nx, ny, nz, argb, light, overlay);
        }
    }

    public static void bezierCurveTube(VertexConsumer vc, PoseStack ps,
                                       Vector3f p0, Vector3f p1, Vector3f p2,
                                       float rStart, float rEnd, int segments, int sides,
                                       int argb, int light, int overlay) {
        Vector3f prev = new Vector3f(p0);
        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            float mt = 1f - t;
            Vector3f cur = new Vector3f(
                mt * mt * p0.x + 2 * mt * t * p1.x + t * t * p2.x,
                mt * mt * p0.y + 2 * mt * t * p1.y + t * t * p2.y,
                mt * mt * p0.z + 2 * mt * t * p1.z + t * t * p2.z
            );
            float r0 = rStart + (rEnd - rStart) * ((float) (i - 1) / segments);
            float r1 = rStart + (rEnd - rStart) * t;
            taperedTube(vc, ps, prev, cur, r0, r1, sides, argb, light, overlay);
            prev = cur;
        }
    }

    public static void crescentBlade(VertexConsumer vc, PoseStack ps,
                                     float radius, float width, float thickness,
                                     float startRad, float endRad, int segments,
                                     int argb, int light, int overlay) {
        for (int i = 0; i < segments; i++) {
            float t0 = (float) i / segments;
            float t1 = (float) (i + 1) / segments;
            float a0 = startRad + (endRad - startRad) * t0;
            float a1 = startRad + (endRad - startRad) * t1;
            float w0 = width * (float) Math.sin(t0 * Math.PI);
            float w1 = width * (float) Math.sin(t1 * Math.PI);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float ix0 = c0 * radius, iy0 = s0 * radius;
            float ox0 = c0 * (radius + w0), oy0 = s0 * (radius + w0);
            float ix1 = c1 * radius, iy1 = s1 * radius;
            float ox1 = c1 * (radius + w1), oy1 = s1 * (radius + w1);
            quadEntity(vc, ps, ix0, iy0, thickness, ox0, oy0, 0f, ox1, oy1, 0f, ix1, iy1, thickness, 0f, 0.2f, 1f, argb, light, overlay);
            quadEntity(vc, ps, ix1, iy1, -thickness, ox1, oy1, 0f, ox0, oy0, 0f, ix0, iy0, -thickness, 0f, 0.2f, -1f, argb, light, overlay);
        }
    }

    public static void arch(VertexConsumer vc, PoseStack ps,
                            float spanRadius, float height, float tubeRadius,
                            int segments, int sides, int argb, int light, int overlay) {
        Vector3f prev = new Vector3f(-spanRadius, 0f, 0f);
        for (int i = 1; i <= segments; i++) {
            double ang = Math.PI * i / segments;
            Vector3f cur = new Vector3f(
                (float) (-Math.cos(ang) * spanRadius),
                (float) (Math.sin(ang) * height),
                0f
            );
            taperedTube(vc, ps, prev, cur, tubeRadius, tubeRadius, sides, argb, light, overlay);
            prev = cur;
        }
    }

    public static void quadColor(VertexConsumer vc, Matrix4f m,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2,
                                 float x3, float y3, float z3,
                                 float x4, float y4, float z4,
                                 int r, int g, int b, int a) {
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).endVertex();
        vc.vertex(m, x4, y4, z4).color(r, g, b, a).endVertex();
    }

    private SLFMeshLib() {}
}
