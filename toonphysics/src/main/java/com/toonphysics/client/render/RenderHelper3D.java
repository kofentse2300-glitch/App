package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.core.CartoonMath;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Pure-Forge cel-shaded 3D cartoon mesh builder with crisp 3-band toon shading,
 * mathematically verified CCW outward winding, and inverted-hull thick ink outlines
 * (rendered via back-face-culled CW expanded shells — zero shaders or external libs).
 */
public final class RenderHelper3D {
    public static final ResourceLocation WHITE =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/white_pixel.png");

    public static final int INK = 0xFF141218;
    private static final float INK_R = 0.078F;
    private static final float INK_G = 0.071F;
    private static final float INK_B = 0.094F;

    // Warm key light direction (normalized) for bold comic cel shading
    private static final float LX = 0.37F;
    private static final float LY = 0.84F;
    private static final float LZ = 0.40F;

    private RenderHelper3D() {}

    public static VertexConsumer solid(MultiBufferSource buf) {
        return buf.getBuffer(RenderType.entitySolid(WHITE));
    }

    public static VertexConsumer cutoutNoCull(MultiBufferSource buf) {
        return buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
    }

    public static VertexConsumer translucent(MultiBufferSource buf) {
        return buf.getBuffer(RenderType.entityTranslucent(WHITE));
    }

    /** Crisp 4-band cartoon cel-shading ramp from outward normal. */
    public static float toonShade(float nx, float ny, float nz) {
        float dot = nx * LX + ny * LY + nz * LZ;
        if (dot > 0.56F) return 1.12F;
        if (dot > 0.08F) return 0.96F;
        if (dot > -0.36F) return 0.74F;
        return 0.54F;
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }

    private static float red(int argb) { return ((argb >>> 16) & 0xFF) / 255.0F; }
    private static float green(int argb) { return ((argb >>> 8) & 0xFF) / 255.0F; }
    private static float blue(int argb) { return (argb & 0xFF) / 255.0F; }
    private static float alpha(int argb) { return ((argb >>> 24) & 0xFF) / 255.0F; }

    /**
     * Emits a single quad with winding strictly aligned to (nx, ny, nz).
     * When invertWinding is true, emits CW back-faces for inverted-hull ink outlines.
     */
    public static void quad(Matrix4f m, Matrix3f n, VertexConsumer vc,
                            float x0, float y0, float z0,
                            float x1, float y1, float z1,
                            float x2, float y2, float z2,
                            float x3, float y3, float z3,
                            float nx, float ny, float nz,
                            float r, float g, float b, float a,
                            int light, boolean invertWinding) {
        // Newell diagonal cross product handles both full quads and degenerate triangle caps
        float ax = x1 - x0, ay = y1 - y0, az = z1 - z0;
        float bx = x2 - x0, by = y2 - y0, bz = z2 - z0;
        float dx = x3 - x0, dy = y3 - y0, dz = z3 - z0;
        float cx = (ay * bz - az * by) + (by * dz - bz * dy);
        float cy = (az * bx - ax * bz) + (bz * dx - bx * dz);
        float cz = (ax * by - ay * bx) + (bx * dy - by * dx);
        boolean ccw = (cx * nx + cy * ny + cz * nz) >= 0.0F;
        boolean flip = (ccw == invertWinding);

        float cr = clamp01(r), cg = clamp01(g), cb = clamp01(b), ca = clamp01(a);
        if (!flip) {
            vc.vertex(m, x0, y0, z0).color(cr, cg, cb, ca).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
            vc.vertex(m, x1, y1, z1).color(cr, cg, cb, ca).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
            vc.vertex(m, x2, y2, z2).color(cr, cg, cb, ca).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
            vc.vertex(m, x3, y3, z3).color(cr, cg, cb, ca).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        } else {
            vc.vertex(m, x0, y0, z0).color(cr, cg, cb, ca).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
            vc.vertex(m, x3, y3, z3).color(cr, cg, cb, ca).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
            vc.vertex(m, x2, y2, z2).color(cr, cg, cb, ca).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
            vc.vertex(m, x1, y1, z1).color(cr, cg, cb, ca).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        }
    }

    /** Cel-shaded box with optional inverted-hull ink outline. */
    public static void box(PoseStack ps, MultiBufferSource buf,
                           float x0, float y0, float z0, float x1, float y1, float z1,
                           int argb, int light, float outline) {
        VertexConsumer vc = solid(buf);
        emitBox(ps.last().pose(), ps.last().normal(), vc, x0, y0, z0, x1, y1, z1, argb, light, false);
        if (outline > 0.0005F) {
            emitBox(ps.last().pose(), ps.last().normal(), vc,
                    x0 - outline, y0 - outline, z0 - outline,
                    x1 + outline, y1 + outline, z1 + outline,
                    INK, LightTexture.FULL_BRIGHT, true);
        }
    }

    private static void emitBox(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int argb, int light, boolean inv) {
        float r = red(argb), g = green(argb), b = blue(argb), a = alpha(argb);
        float[][] faces = {
            {0, 1, 0,  x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0},
            {0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1},
            {0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0},
            {0, 0, 1,  x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1},
            {-1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
            {1, 0, 0,  x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}
        };
        for (float[] f : faces) {
            float s = inv ? 1.0F : toonShade(f[0], f[1], f[2]);
            quad(m, n, vc, f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10], f[11], f[12], f[13], f[14],
                    f[0], f[1], f[2], r * s, g * s, b * s, a, light, inv);
        }
    }

    /** Multi-sided cylinder / tapered frustum along the Y axis with optional ink outline. */
    public static void frustumY(PoseStack ps, MultiBufferSource buf,
                                float cx, float y0, float cz, float r0, float y1, float r1,
                                int sides, int argb, boolean capBot, boolean capTop,
                                int light, float outline) {
        VertexConsumer vc = solid(buf);
        emitFrustumY(ps.last().pose(), ps.last().normal(), vc, cx, y0, cz, r0, y1, r1, sides, argb, argb, capBot, capTop, light, false);
        if (outline > 0.0005F) {
            emitFrustumY(ps.last().pose(), ps.last().normal(), vc,
                    cx, y0 - outline, cz, r0 + outline, y1 + outline, r1 + outline,
                    sides, INK, INK, capBot, capTop, LightTexture.FULL_BRIGHT, true);
        }
    }

    private static void emitFrustumY(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                     float cx, float y0, float cz, float r0, float y1, float r1,
                                     int sides, int colA, int colB, boolean capBot, boolean capTop,
                                     int light, boolean inv) {
        float dy = y1 - y0;
        float dr = r0 - r1;
        float len = (float) Math.hypot(dy, dr);
        if (len < 1e-5F) len = 1.0F;
        float ny = dr / len;
        float nr = dy / len;

        for (int i = 0; i < sides; i++) {
            double a0 = (Math.PI * 2.0 * i) / sides;
            double a1 = (Math.PI * 2.0 * (i + 1)) / sides;
            double am = (a0 + a1) * 0.5;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float nx = (float) Math.cos(am) * nr;
            float nz = (float) Math.sin(am) * nr;
            int col = (i % 2 == 0) ? colA : colB;
            float sh = inv ? 1.0F : toonShade(nx, ny, nz);
            float r = red(col) * sh, g = green(col) * sh, b = blue(col) * sh;

            quad(m, n, vc,
                    cx + c0 * r0, y0, cz + s0 * r0,
                    cx + c1 * r0, y0, cz + s1 * r0,
                    cx + c1 * r1, y1, cz + s1 * r1,
                    cx + c0 * r1, y1, cz + s0 * r1,
                    nx, ny, nz, r, g, b, 1.0F, light, inv);

            if (capTop && r1 > 1e-4F) {
                float ts = inv ? 1.0F : toonShade(0, 1, 0);
                quad(m, n, vc,
                        cx, y1, cz,
                        cx, y1, cz,
                        cx + c1 * r1, y1, cz + s1 * r1,
                        cx + c0 * r1, y1, cz + s0 * r1,
                        0, 1, 0, red(col) * ts, green(col) * ts, blue(col) * ts, 1.0F, light, inv);
            }
            if (capBot && r0 > 1e-4F) {
                float bs = inv ? 1.0F : toonShade(0, -1, 0);
                quad(m, n, vc,
                        cx, y0, cz,
                        cx, y0, cz,
                        cx + c0 * r0, y0, cz + s0 * r0,
                        cx + c1 * r0, y0, cz + s1 * r0,
                        0, -1, 0, red(col) * bs, green(col) * bs, blue(col) * bs, 1.0F, light, inv);
            }
        }
    }

    /** Multi-sided cylinder/frustum along Z with alternating stripe colors (for mallet barrel!). */
    public static void frustumZ(PoseStack ps, MultiBufferSource buf,
                                float cx, float cy, float z0, float r0, float z1, float r1,
                                int sides, int colA, int colB, boolean capBack, boolean capFront,
                                int light, float outline) {
        VertexConsumer vc = solid(buf);
        emitFrustumZ(ps.last().pose(), ps.last().normal(), vc, cx, cy, z0, r0, z1, r1, sides, colA, colB, capBack, capFront, light, false);
        if (outline > 0.0005F) {
            emitFrustumZ(ps.last().pose(), ps.last().normal(), vc,
                    cx, cy, z0 - outline, r0 + outline, z1 + outline, r1 + outline,
                    sides, INK, INK, capBack, capFront, LightTexture.FULL_BRIGHT, true);
        }
    }

    private static void emitFrustumZ(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                     float cx, float cy, float z0, float r0, float z1, float r1,
                                     int sides, int colA, int colB, boolean capBack, boolean capFront,
                                     int light, boolean inv) {
        float dz = z1 - z0;
        float dr = r0 - r1;
        float len = (float) Math.hypot(dz, dr);
        if (len < 1e-5F) len = 1.0F;
        float nz = dr / len;
        float nr = dz / len;

        for (int i = 0; i < sides; i++) {
            double a0 = (Math.PI * 2.0 * i) / sides;
            double a1 = (Math.PI * 2.0 * (i + 1)) / sides;
            double am = (a0 + a1) * 0.5;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float nx = (float) Math.cos(am) * nr;
            float ny = (float) Math.sin(am) * nr;
            int col = (i % 2 == 0) ? colA : colB;
            float sh = inv ? 1.0F : toonShade(nx, ny, nz);
            float r = red(col) * sh, g = green(col) * sh, b = blue(col) * sh;

            quad(m, n, vc,
                    cx + c0 * r0, cy + s0 * r0, z0,
                    cx + c1 * r0, cy + s1 * r0, z0,
                    cx + c1 * r1, cy + s1 * r1, z1,
                    cx + c0 * r1, cy + s0 * r1, z1,
                    nx, ny, nz, r, g, b, 1.0F, light, inv);

            if (capFront && r1 > 1e-4F) {
                float fs = inv ? 1.0F : toonShade(0, 0, 1);
                quad(m, n, vc,
                        cx, cy, z1,
                        cx + c0 * r1, cy + s0 * r1, z1,
                        cx + c1 * r1, cy + s1 * r1, z1,
                        cx, cy, z1,
                        0, 0, 1, red(col) * fs, green(col) * fs, blue(col) * fs, 1.0F, light, inv);
            }
            if (capBack && r0 > 1e-4F) {
                float bs = inv ? 1.0F : toonShade(0, 0, -1);
                quad(m, n, vc,
                        cx, cy, z0,
                        cx + c1 * r0, cy + s1 * r0, z0,
                        cx + c0 * r0, cy + s0 * r0, z0,
                        cx, cy, z0,
                        0, 0, -1, red(col) * bs, green(col) * bs, blue(col) * bs, 1.0F, light, inv);
            }
        }
    }

    /** Multi-sided tapered frustum along X (for curved anvil horn!). */
    public static void frustumX(PoseStack ps, MultiBufferSource buf,
                                float x0, float cy0, float cz0, float r0,
                                float x1, float cy1, float cz1, float r1,
                                int sides, int argb, boolean capNeg, boolean capPos,
                                int light, float outline) {
        VertexConsumer vc = solid(buf);
        emitFrustumX(ps.last().pose(), ps.last().normal(), vc, x0, cy0, cz0, r0, x1, cy1, cz1, r1, sides, argb, capNeg, capPos, light, false);
        if (outline > 0.0005F) {
            emitFrustumX(ps.last().pose(), ps.last().normal(), vc,
                    x0 - outline, cy0, cz0, r0 + outline, x1 + outline, cy1, cz1, r1 + outline,
                    sides, INK, capNeg, capPos, LightTexture.FULL_BRIGHT, true);
        }
    }

    private static void emitFrustumX(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                     float x0, float cy0, float cz0, float r0,
                                     float x1, float cy1, float cz1, float r1,
                                     int sides, int argb, boolean capNeg, boolean capPos,
                                     int light, boolean inv) {
        float dx = x1 - x0;
        float dr = r0 - r1;
        float len = (float) Math.hypot(dx, dr);
        if (len < 1e-5F) len = 1.0F;
        float nx = dr / len;
        float nr = dx / len;
        float br = red(argb), bg = green(argb), bb = blue(argb);

        for (int i = 0; i < sides; i++) {
            double a0 = (Math.PI * 2.0 * i) / sides;
            double a1 = (Math.PI * 2.0 * (i + 1)) / sides;
            double am = (a0 + a1) * 0.5;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float ny = (float) Math.cos(am) * nr;
            float nz = (float) Math.sin(am) * nr;
            float sh = inv ? 1.0F : toonShade(nx, ny, nz);

            quad(m, n, vc,
                    x0, cy0 + c0 * r0, cz0 + s0 * r0,
                    x0, cy0 + c1 * r0, cz0 + s1 * r0,
                    x1, cy1 + c1 * r1, cz1 + s1 * r1,
                    x1, cy1 + c0 * r1, cz1 + s0 * r1,
                    nx, ny, nz, br * sh, bg * sh, bb * sh, 1.0F, light, inv);
            if (capPos && r1 > 1e-4F) {
                float ps = inv ? 1.0F : toonShade(1, 0, 0);
                quad(m, n, vc,
                        x1, cy1, cz1,
                        x1, cy1 + c0 * r1, cz1 + s0 * r1,
                        x1, cy1 + c1 * r1, cz1 + s1 * r1,
                        x1, cy1, cz1,
                        1, 0, 0, br * ps, bg * ps, bb * ps, 1.0F, light, inv);
            }
            if (capNeg && r0 > 1e-4F) {
                float ns = inv ? 1.0F : toonShade(-1, 0, 0);
                quad(m, n, vc,
                        x0, cy0, cz0,
                        x0, cy0 + c1 * r0, cz0 + s1 * r0,
                        x0, cy0 + c0 * r0, cz0 + s0 * r0,
                        x0, cy0, cz0,
                        -1, 0, 0, br * ns, bg * ns, bb * ns, 1.0F, light, inv);
            }
        }
    }

    /** True smooth cel-shaded UV ellipsoid/sphere with optional inverted-hull ink outline. */
    public static void sphere(PoseStack ps, MultiBufferSource buf,
                              float cx, float cy, float cz, float rx, float ry, float rz,
                              int slices, int stacks, int argb, int light, float outline) {
        VertexConsumer vc = solid(buf);
        emitSphere(ps.last().pose(), ps.last().normal(), vc, cx, cy, cz, rx, ry, rz, slices, stacks, argb, light, false);
        if (outline > 0.0005F) {
            emitSphere(ps.last().pose(), ps.last().normal(), vc,
                    cx, cy, cz, rx + outline, ry + outline, rz + outline,
                    slices, stacks, INK, LightTexture.FULL_BRIGHT, true);
        }
    }

    private static void emitSphere(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                   float cx, float cy, float cz, float rx, float ry, float rz,
                                   int slices, int stacks, int argb, int light, boolean inv) {
        float br = red(argb), bg = green(argb), bb = blue(argb);
        for (int st = 0; st < stacks; st++) {
            double p0 = -Math.PI * 0.5 + (Math.PI * st) / stacks;
            double p1 = -Math.PI * 0.5 + (Math.PI * (st + 1)) / stacks;
            double pm = (p0 + p1) * 0.5;
            float cp0 = (float) Math.cos(p0), sp0 = (float) Math.sin(p0);
            float cp1 = (float) Math.cos(p1), sp1 = (float) Math.sin(p1);
            float cpm = (float) Math.cos(pm), spm = (float) Math.sin(pm);

            for (int sl = 0; sl < slices; sl++) {
                double t0 = (Math.PI * 2.0 * sl) / slices;
                double t1 = (Math.PI * 2.0 * (sl + 1)) / slices;
                double tm = (t0 + t1) * 0.5;
                float ct0 = (float) Math.cos(t0), st0 = (float) Math.sin(t0);
                float ct1 = (float) Math.cos(t1), st1 = (float) Math.sin(t1);
                float nx = cpm * (float) Math.cos(tm);
                float ny = spm;
                float nz = cpm * (float) Math.sin(tm);
                float sh = inv ? 1.0F : toonShade(nx, ny, nz);

                quad(m, n, vc,
                        cx + rx * cp0 * ct0, cy + ry * sp0, cz + rz * cp0 * st0,
                        cx + rx * cp0 * ct1, cy + ry * sp0, cz + rz * cp0 * st1,
                        cx + rx * cp1 * ct1, cy + ry * sp1, cz + rz * cp1 * st1,
                        cx + rx * cp1 * ct0, cy + ry * sp1, cz + rz * cp1 * st0,
                        nx, ny, nz, br * sh, bg * sh, bb * sh, 1.0F, light, inv);
            }
        }
    }

    /** True extruded beveled 5-point 3D golden star (faces +Z/-Z). */
    public static void star3D(PoseStack ps, MultiBufferSource buf,
                              float cx, float cy, float cz, float rOut, float rIn, float halfDepth,
                              int argb, int light, float outline) {
        VertexConsumer vc = solid(buf);
        emitStar(ps.last().pose(), ps.last().normal(), vc, cx, cy, cz, rOut, rIn, halfDepth, argb, light, false);
        if (outline > 0.0005F) {
            emitStar(ps.last().pose(), ps.last().normal(), vc,
                    cx, cy, cz, rOut + outline * 1.45F, rIn + outline * 1.15F, halfDepth + outline,
                    INK, LightTexture.FULL_BRIGHT, true);
        }
    }

    private static void emitStar(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                 float cx, float cy, float cz, float rOut, float rIn, float hd,
                                 int argb, int light, boolean inv) {
        float br = red(argb), bg = green(argb), bb = blue(argb);
        float zF = cz + hd, zB = cz - hd;
        for (int i = 0; i < 5; i++) {
            double aTip = Math.PI * 0.5 + i * (Math.PI * 2.0 / 5.0);
            double aLeft = aTip - Math.PI / 5.0;
            double aRight = aTip + Math.PI / 5.0;
            float tx = cx + (float) Math.cos(aTip) * rOut;
            float ty = cy + (float) Math.sin(aTip) * rOut;
            float lx = cx + (float) Math.cos(aLeft) * rIn;
            float ly = cy + (float) Math.sin(aLeft) * rIn;
            float rx = cx + (float) Math.cos(aRight) * rIn;
            float ry = cy + (float) Math.sin(aRight) * rIn;

            // Front bevel diamond (center -> left -> tip -> right)
            float sf = inv ? 1.0F : 1.08F;
            quad(m, n, vc, cx, cy, zF + hd * 0.25F, lx, ly, zF, tx, ty, zF, rx, ry, zF,
                    0, 0, 1, br * sf, bg * sf, bb * sf, 1.0F, light, inv);
            // Back bevel diamond
            float sb = inv ? 1.0F : 0.78F;
            quad(m, n, vc, cx, cy, zB - hd * 0.25F, rx, ry, zB, tx, ty, zB, lx, ly, zB,
                    0, 0, -1, br * sb, bg * sb, bb * sb, 1.0F, light, inv);
            // Two outer side edges
            float ex1 = tx - lx, ey1 = ty - ly;
            float el1 = (float) Math.hypot(ex1, ey1); if (el1 < 1e-5F) el1 = 1;
            float nx1 = ey1 / el1, ny1 = -ex1 / el1;
            float ss1 = inv ? 1.0F : toonShade(nx1, ny1, 0);
            quad(m, n, vc, lx, ly, zB, lx, ly, zF, tx, ty, zF, tx, ty, zB,
                    nx1, ny1, 0, br * ss1, bg * ss1, bb * ss1, 1.0F, light, inv);

            float ex2 = rx - tx, ey2 = ry - ty;
            float el2 = (float) Math.hypot(ex2, ey2); if (el2 < 1e-5F) el2 = 1;
            float nx2 = ey2 / el2, ny2 = -ex2 / el2;
            float ss2 = inv ? 1.0F : toonShade(nx2, ny2, 0);
            quad(m, n, vc, tx, ty, zB, tx, ty, zF, rx, ry, zF, rx, ry, zB,
                    nx2, ny2, 0, br * ss2, bg * ss2, bb * ss2, 1.0F, light, inv);
        }
    }

    /** True smooth cylindrical rubber-hose tube along a quadratic Bezier curve. */
    public static void tubeBezier(PoseStack ps, MultiBufferSource buf,
                                  float x0, float y0, float z0,
                                  float cx, float cy, float cz,
                                  float x1, float y1, float z1,
                                  float r0, float r1, int segs, int sides,
                                  int argb, int light, float outline) {
        float[][] pts = new float[segs + 1][4];
        for (int i = 0; i <= segs; i++) {
            float t = (float) i / segs;
            pts[i][0] = CartoonMath.quadBezier(x0, cx, x1, t);
            pts[i][1] = CartoonMath.quadBezier(y0, cy, y1, t);
            pts[i][2] = CartoonMath.quadBezier(z0, cz, z1, t);
            pts[i][3] = CartoonMath.lerp(r0, r1, t);
        }
        tubePolyline(ps, buf, pts, sides, argb, light, outline);
    }

    /** True smooth 3D helical spring coil (for the Bouncy Spring!). */
    public static void helixCoil(PoseStack ps, MultiBufferSource buf,
                                 float cx, float y0, float cz,
                                 float coilR, float wireR, float height, float turns,
                                 int steps, int sides, int argb, int light, float outline) {
        float[][] pts = new float[steps + 1][4];
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            double ang = t * turns * Math.PI * 2.0;
            // Subtle hourglass flair like a real cartoon coil spring
            float r = coilR * (1.0F - 0.14F * (float) Math.sin(t * Math.PI));
            pts[i][0] = cx + (float) Math.cos(ang) * r;
            pts[i][1] = y0 + t * height;
            pts[i][2] = cz + (float) Math.sin(ang) * r;
            pts[i][3] = wireR;
        }
        tubePolyline(ps, buf, pts, sides, argb, light, outline);
    }

    /** Sweeps a smooth cylindrical tube along pts[i] = {x, y, z, radius} using parallel transport. */
    public static void tubePolyline(PoseStack ps, MultiBufferSource buf,
                                    float[][] pts, int sides, int argb, int light, float outline) {
        if (pts.length < 2) return;
        VertexConsumer vc = solid(buf);
        emitTube(ps.last().pose(), ps.last().normal(), vc, pts, sides, argb, light, 0.0F, false);
        if (outline > 0.0005F) {
            emitTube(ps.last().pose(), ps.last().normal(), vc, pts, sides, INK, LightTexture.FULL_BRIGHT, outline, true);
        }
    }

    private static void emitTube(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                 float[][] pts, int sides, int argb, int light, float extraR, boolean inv) {
        int count = pts.length;
        float br = red(argb), bg = green(argb), bb = blue(argb);
        float[][] rings = new float[count][sides * 3];
        float[][] norms = new float[count][sides * 3];

        // Initial tangent and stable orthogonal frame
        float tx = pts[1][0] - pts[0][0], ty = pts[1][1] - pts[0][1], tz = pts[1][2] - pts[0][2];
        float tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (tl < 1e-5F) { tx = 0; ty = 1; tz = 0; tl = 1; }
        tx /= tl; ty /= tl; tz /= tl;

        float ux = Math.abs(ty) < 0.9F ? 0.0F : 1.0F;
        float uy = Math.abs(ty) < 0.9F ? 1.0F : 0.0F;
        float uz = 0.0F;
        // bx = u x t
        float bx = uy * tz - uz * ty, by = uz * tx - ux * tz, bz = ux * ty - uy * tx;
        float bl = (float) Math.sqrt(bx * bx + by * by + bz * bz);
        bx /= bl; by /= bl; bz /= bl;
        // vx = t x b
        float vx = ty * bz - tz * by, vy = tz * bx - tx * bz, vz = tx * by - ty * bx;

        for (int i = 0; i < count; i++) {
            float ntx, nty, ntz;
            if (i == count - 1) {
                ntx = pts[i][0] - pts[i - 1][0];
                nty = pts[i][1] - pts[i - 1][1];
                ntz = pts[i][2] - pts[i - 1][2];
            } else if (i == 0) {
                ntx = tx; nty = ty; ntz = tz;
            } else {
                ntx = pts[i + 1][0] - pts[i - 1][0];
                nty = pts[i + 1][1] - pts[i - 1][1];
                ntz = pts[i + 1][2] - pts[i - 1][2];
            }
            float ntl = (float) Math.sqrt(ntx * ntx + nty * nty + ntz * ntz);
            if (ntl > 1e-5F) {
                ntx /= ntl; nty /= ntl; ntz /= ntl;
                // Re-orthogonalize b against new tangent (parallel transport approximation)
                float dot = bx * ntx + by * nty + bz * ntz;
                bx -= ntx * dot; by -= nty * dot; bz -= ntz * dot;
                float nbl = (float) Math.sqrt(bx * bx + by * by + bz * bz);
                if (nbl > 1e-4F) { bx /= nbl; by /= nbl; bz /= nbl; }
                vx = nty * bz - ntz * by; vy = ntz * bx - ntx * bz; vz = ntx * by - nty * bx;
                tx = ntx; ty = nty; tz = ntz;
            }

            float rad = pts[i][3] + extraR;
            for (int s = 0; s < sides; s++) {
                double ang = (Math.PI * 2.0 * s) / sides;
                float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
                float nx = bx * cs + vx * sn;
                float ny = by * cs + vy * sn;
                float nz = bz * cs + vz * sn;
                norms[i][s * 3] = nx;
                norms[i][s * 3 + 1] = ny;
                norms[i][s * 3 + 2] = nz;
                rings[i][s * 3] = pts[i][0] + nx * rad;
                rings[i][s * 3 + 1] = pts[i][1] + ny * rad;
                rings[i][s * 3 + 2] = pts[i][2] + nz * rad;
            }
        }

        for (int i = 0; i < count - 1; i++) {
            for (int s = 0; s < sides; s++) {
                int sn = (s + 1) % sides;
                float nx = (norms[i][s * 3] + norms[i][sn * 3] + norms[i + 1][s * 3] + norms[i + 1][sn * 3]) * 0.25F;
                float ny = (norms[i][s * 3 + 1] + norms[i][sn * 3 + 1] + norms[i + 1][s * 3 + 1] + norms[i + 1][sn * 3 + 1]) * 0.25F;
                float nz = (norms[i][s * 3 + 2] + norms[i][sn * 3 + 2] + norms[i + 1][s * 3 + 2] + norms[i + 1][sn * 3 + 2]) * 0.25F;
                float sh = inv ? 1.0F : toonShade(nx, ny, nz);
                quad(m, n, vc,
                        rings[i][s * 3], rings[i][s * 3 + 1], rings[i][s * 3 + 2],
                        rings[i][sn * 3], rings[i][sn * 3 + 1], rings[i][sn * 3 + 2],
                        rings[i + 1][sn * 3], rings[i + 1][sn * 3 + 1], rings[i + 1][sn * 3 + 2],
                        rings[i + 1][s * 3], rings[i + 1][s * 3 + 1], rings[i + 1][s * 3 + 2],
                        nx, ny, nz, br * sh, bg * sh, bb * sh, 1.0F, light, inv);
            }
        }
    }

    /** Chunky iconic puffy white 1930s cartoon glove with cuff, 3 fingers & thumb. */
    public static void cartoonGlove(PoseStack ps, MultiBufferSource buf,
                                    float x, float y, float z, float s, int side, int light) {
        int cream = 0xFFFFF8E8;
        int cuff = 0xFFE6DEC8;
        float ol = 0.016F * s;
        // Cuff ring
        frustumY(ps, buf, x, y + 0.055F * s, z, 0.068F * s, y + 0.115F * s, 0.088F * s, 8, cuff, true, true, light, ol);
        // Puffy palm
        sphere(ps, buf, x, y, z, 0.095F * s, 0.088F * s, 0.075F * s, 8, 6, cream, light, ol);
        // 3 chunky fingers
        for (int f = -1; f <= 1; f++) {
            float fx = x + f * 0.048F * s;
            float fy = y - (0.075F + (f == 0 ? 0.016F : 0.0F)) * s;
            sphere(ps, buf, fx, fy, z + 0.015F * s, 0.036F * s, 0.048F * s, 0.036F * s, 6, 4, cream, light, ol * 0.85F);
        }
        // Thumb
        sphere(ps, buf, x - side * 0.088F * s, y + 0.01F * s, z + 0.025F * s, 0.038F * s, 0.034F * s, 0.034F * s, 6, 4, cream, light, ol * 0.85F);
    }

    /** Rounded bulbous 1930s cartoon shoe with toe bulb and crisp white sole. */
    public static void cartoonShoe(PoseStack ps, MultiBufferSource buf,
                                   float x, float y, float z, float s, int col, int light) {
        float ol = 0.016F * s;
        // Sole pad
        sphere(ps, buf, x, y + 0.022F * s, z + 0.035F * s, 0.098F * s, 0.024F * s, 0.155F * s, 8, 4, 0xFFFFF4DC, light, ol * 0.85F);
        // Heel cup
        sphere(ps, buf, x, y + 0.068F * s, z - 0.03F * s, 0.082F * s, 0.062F * s, 0.088F * s, 8, 5, col, light, ol);
        // Big bulbous toe
        sphere(ps, buf, x, y + 0.076F * s, z + 0.095F * s, 0.102F * s, 0.078F * s, 0.105F * s, 8, 6, col, light, ol);
        // Glossy toe highlight
        sphere(ps, buf, x - 0.032F * s, y + 0.125F * s, z + 0.135F * s, 0.032F * s, 0.018F * s, 0.028F * s, 6, 4, 0xFFFFF8E8, LightTexture.FULL_BRIGHT, 0.0F);
    }

    /** Glossy 1930s pie-cut cartoon eye. */
    public static void cartoonEye(PoseStack ps, MultiBufferSource buf,
                                  float x, float y, float z, float r, float blinkScale, int light) {
        float ry = r * 1.28F * Math.max(0.12F, blinkScale);
        sphere(ps, buf, x, y, z, r, ry, r * 0.45F, 8, 6, 0xFFFFFFFF, LightTexture.FULL_BRIGHT, r * 0.22F);
        if (blinkScale > 0.35F) {
            sphere(ps, buf, x, y - r * 0.06F, z + r * 0.36F, r * 0.46F, ry * 0.56F, r * 0.18F, 7, 5, INK, LightTexture.FULL_BRIGHT, 0.0F);
            // Pie-cut white glint wedge
            sphere(ps, buf, x + r * 0.20F, y + ry * 0.22F, z + r * 0.48F, r * 0.20F, ry * 0.20F, r * 0.10F, 5, 4, 0xFFFFFFFF, LightTexture.FULL_BRIGHT, 0.0F);
        }
    }

    /** Double-sided horizontal shockwave ring (XZ plane) for 3D comic impacts. */
    public static void ring3D(PoseStack ps, VertexConsumer vc,
                              float rIn, float rOut, int segs,
                              float r, float g, float b, float a, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            quad(m, n, vc, c0 * rIn, 0, s0 * rIn, c0 * rOut, 0, s0 * rOut, c1 * rOut, 0, s1 * rOut, c1 * rIn, 0, s1 * rIn,
                    0, 1, 0, r, g, b, a, light, false);
            quad(m, n, vc, c0 * rIn, 0, s0 * rIn, c0 * rOut, 0, s0 * rOut, c1 * rOut, 0, s1 * rOut, c1 * rIn, 0, s1 * rIn,
                    0, -1, 0, r, g, b, a, light, true);
        }
    }

    /** Curved 3D motion-blur smear crescent arc in the XZ plane. */
    public static void smearArcXZ(PoseStack ps, VertexConsumer vc,
                                  float rIn, float rOut, float startDeg, float endDeg, int segs,
                                  float r, float g, float b, float a, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (int i = 0; i < segs; i++) {
            float u0 = (float) i / segs;
            float u1 = (float) (i + 1) / segs;
            // Taper width to crisp crescent tips at start & end
            float w0 = (float) Math.sin(u0 * Math.PI);
            float w1 = (float) Math.sin(u1 * Math.PI);
            float ri0 = CartoonMath.lerp(rOut, rIn, w0);
            float ri1 = CartoonMath.lerp(rOut, rIn, w1);
            double a0 = Math.toRadians(CartoonMath.lerp(startDeg, endDeg, u0));
            double a1 = Math.toRadians(CartoonMath.lerp(startDeg, endDeg, u1));
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float al = a * (0.25F + 0.75F * ((u0 + u1) * 0.5F));
            quad(m, n, vc, c0 * ri0, 0, s0 * ri0, c0 * rOut, 0, s0 * rOut, c1 * rOut, 0, s1 * rOut, c1 * ri1, 0, s1 * ri1,
                    0, 1, 0, r, g, b, al, light, false);
            quad(m, n, vc, c0 * ri0, 0, s0 * ri0, c0 * rOut, 0, s0 * rOut, c1 * rOut, 0, s1 * rOut, c1 * ri1, 0, s1 * ri1,
                    0, -1, 0, r, g, b, al, light, true);
        }
    }

    /** Flat 2D quad helper for textured sprites. */
    public static void face(Matrix4f m, Matrix3f n, VertexConsumer vc,
                            float x0, float y0, float z0,
                            float x1, float y1, float z1,
                            float x2, float y2, float z2,
                            float x3, float y3, float z3,
                            float nx, float ny, float nz,
                            float r, float g, float b, float a, int light,
                            float u0, float v0, float u1, float v1) {
        float cr = clamp01(r), cg = clamp01(g), cb = clamp01(b), ca = clamp01(a);
        vc.vertex(m, x0, y0, z0).color(cr, cg, cb, ca).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(cr, cg, cb, ca).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(cr, cg, cb, ca).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(cr, cg, cb, ca).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    /** Backwards-compatible un-outlined colored box helper for extruded doodle voxels. */
    public static void coloredBox(PoseStack ps, VertexConsumer vc,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  int argb, int light, float sideShade) {
        emitBox(ps.last().pose(), ps.last().normal(), vc, x0, y0, z0, x1, y1, z1, argb, light, false);
    }

    public static void coloredBox(PoseStack ps, VertexConsumer vc,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  int argb, int light) {
        emitBox(ps.last().pose(), ps.last().normal(), vc, x0, y0, z0, x1, y1, z1, argb, light, false);
    }
}
