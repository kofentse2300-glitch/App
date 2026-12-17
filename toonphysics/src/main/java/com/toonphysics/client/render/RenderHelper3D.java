package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.core.CartoonMath;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Low-level shaded 3D box & curved rubber-hose Bézier tube builder for NEW_ENTITY VertexConsumers. */
public final class RenderHelper3D {
    public static final ResourceLocation WHITE =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/white_pixel.png");

    private RenderHelper3D() {}

    public static void coloredBox(PoseStack ps, VertexConsumer vc,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  int argb, int light) {
        coloredBox(ps, vc, x0, y0, z0, x1, y1, z1, argb, light, 1.0F);
    }

    public static void coloredBox(PoseStack ps, VertexConsumer vc,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  int argb, int light, float sideShade) {
        float a = ((argb >>> 24) & 0xFF) / 255.0F;
        float r = ((argb >>> 16) & 0xFF) / 255.0F;
        float g = ((argb >>> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();

        // Top (+Y)
        face(m, n, vc, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, r * 1.05F, g * 1.05F, b * 1.05F, a, light, 0, 0, 1, 1);
        // Bottom (-Y)
        face(m, n, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, r * 0.58F * sideShade, g * 0.58F * sideShade, b * 0.58F * sideShade, a, light, 0, 0, 1, 1);
        // North (-Z)
        face(m, n, vc, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r * 0.88F, g * 0.88F, b * 0.88F, a, light, 0, 0, 1, 1);
        // South (+Z)
        face(m, n, vc, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r * 0.96F, g * 0.96F, b * 0.96F, a, light, 0, 0, 1, 1);
        // West (-X)
        face(m, n, vc, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, r * 0.72F * sideShade, g * 0.72F * sideShade, b * 0.72F * sideShade, a, light, 0, 0, 1, 1);
        // East (+X)
        face(m, n, vc, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, r * 0.78F * sideShade, g * 0.78F * sideShade, b * 0.78F * sideShade, a, light, 0, 0, 1, 1);
    }

    public static void uvBox(PoseStack ps, VertexConsumer vc,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float u0, float v0, float u1, float v1, int light) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        face(m, n, vc, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, 1.0F, 1.0F, 1.0F, 1, light, u0, v0, u1, v1);
        face(m, n, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, 0.72F, 0.72F, 0.72F, 1, light, u0, v0, u1, v1);
        face(m, n, vc, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, 0.90F, 0.90F, 0.90F, 1, light, u0, v0, u1, v1);
        face(m, n, vc, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, 0.96F, 0.96F, 0.96F, 1, light, u0, v0, u1, v1);
        face(m, n, vc, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, 0.80F, 0.80F, 0.80F, 1, light, u0, v0, u1, v1);
        face(m, n, vc, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, 0.84F, 0.84F, 0.84F, 1, light, u0, v0, u1, v1);
    }

    /** Renders a smooth curved 6-segment rubber-hose limb along a quadratic Bezier curve. */
    public static void rubberHoseLimb(PoseStack ps, VertexConsumer vc,
                                      float x0, float y0, float z0,
                                      float cx, float cy, float cz,
                                      float x1, float y1, float z1,
                                      float radius, int segments, int argb, int light) {
        float px = x0, py = y0, pz = z0;
        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            float nx = CartoonMath.quadBezier(x0, cx, x1, t);
            float ny = CartoonMath.quadBezier(y0, cy, y1, t);
            float nz = CartoonMath.quadBezier(z0, cz, z1, t);
            float mx = (px + nx) * 0.5F;
            float my = (py + ny) * 0.5F;
            float mz = (pz + nz) * 0.5F;
            float rx = radius + Math.abs(nx - px) * 0.52F;
            float ry = radius + Math.abs(ny - py) * 0.52F;
            float rz = radius + Math.abs(nz - pz) * 0.52F;
            coloredBox(ps, vc, mx - rx, my - ry, mz - rz, mx + rx, my + ry, mz + rz, argb, light);
            px = nx; py = ny; pz = nz;
        }
    }

    public static void face(Matrix4f m, Matrix3f n, VertexConsumer vc,
                            float x0, float y0, float z0,
                            float x1, float y1, float z1,
                            float x2, float y2, float z2,
                            float x3, float y3, float z3,
                            float nx, float ny, float nz,
                            float r, float g, float b, float a, int light,
                            float u0, float v0, float u1, float v1) {
        float cr = Math.min(1.0F, Math.max(0.0F, r));
        float cg = Math.min(1.0F, Math.max(0.0F, g));
        float cb = Math.min(1.0F, Math.max(0.0F, b));
        vc.vertex(m, x0, y0, z0).color(cr, cg, cb, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(cr, cg, cb, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(cr, cg, cb, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(cr, cg, cb, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
