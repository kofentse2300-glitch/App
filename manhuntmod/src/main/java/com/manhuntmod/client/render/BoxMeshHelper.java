package com.manhuntmod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Draws UV-mapped 3D boxes in 1/16th block units using NEW_ENTITY vertex format. */
public final class BoxMeshHelper {
    private BoxMeshHelper() {}

    public static void drawBox(PoseStack ps, VertexConsumer vc, int light, int overlay,
                               float x0, float y0, float z0, float x1, float y1, float z1,
                               float u0, float v0, float u1, float v1,
                               float r, float g, float b, float a) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();

        float sx0 = x0 / 16.0F, sy0 = y0 / 16.0F, sz0 = z0 / 16.0F;
        float sx1 = x1 / 16.0F, sy1 = y1 / 16.0F, sz1 = z1 / 16.0F;
        float tu0 = u0 / 64.0F, tv0 = v0 / 64.0F, tu1 = u1 / 64.0F, tv1 = v1 / 64.0F;

        // North (-Z)
        quad(vc, m, n, light, overlay, sx0, sy0, sz0, sx0, sy1, sz0, sx1, sy1, sz0, sx1, sy0, sz0, tu0, tv0, tu1, tv1, r * 0.85F, g * 0.85F, b * 0.85F, a, 0, 0, -1);
        // South (+Z)
        quad(vc, m, n, light, overlay, sx1, sy0, sz1, sx1, sy1, sz1, sx0, sy1, sz1, sx0, sy0, sz1, tu0, tv0, tu1, tv1, r * 0.85F, g * 0.85F, b * 0.85F, a, 0, 0, 1);
        // West (-X)
        quad(vc, m, n, light, overlay, sx0, sy0, sz1, sx0, sy1, sz1, sx0, sy1, sz0, sx0, sy0, sz0, tu0, tv0, tu1, tv1, r * 0.72F, g * 0.72F, b * 0.72F, a, -1, 0, 0);
        // East (+X)
        quad(vc, m, n, light, overlay, sx1, sy0, sz0, sx1, sy1, sz0, sx1, sy1, sz1, sx1, sy0, sz1, tu0, tv0, tu1, tv1, r * 0.72F, g * 0.72F, b * 0.72F, a, 1, 0, 0);
        // Up (+Y)
        quad(vc, m, n, light, overlay, sx0, sy1, sz0, sx0, sy1, sz1, sx1, sy1, sz1, sx1, sy1, sz0, tu0, tv0, tu1, tv1, r, g, b, a, 0, 1, 0);
        // Down (-Y)
        quad(vc, m, n, light, overlay, sx0, sy0, sz1, sx0, sy0, sz0, sx1, sy0, sz0, sx1, sy0, sz1, tu0, tv0, tu1, tv1, r * 0.58F, g * 0.58F, b * 0.58F, a, 0, -1, 0);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int overlay,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float r, float g, float b, float a,
                             float nx, float ny, float nz) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
