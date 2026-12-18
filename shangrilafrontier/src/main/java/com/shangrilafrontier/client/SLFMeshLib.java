package com.shangrilafrontier.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.shangrilafrontier.ShangriLaFrontierMod;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * UV-mapped, cel-shaded procedural 3D geometry library backed by a 4x4 painted material atlas.
 * Every primitive supports real surface grain, 3-band anime toon lighting, and crisp ink outlines.
 */
public final class SLFMeshLib {
    public static final ResourceLocation ATLAS_TEX =
        new ResourceLocation(ShangriLaFrontierMod.MOD_ID, "textures/entity/atlas_clay.png");

    public static final ResourceLocation TERRAIN_ATLAS_TEX =
        new ResourceLocation(ShangriLaFrontierMod.MOD_ID, "textures/environment/clay_terrain_atlas.png");

    /** 16 painted material tiles inside textures/entity/atlas_clay.png (4x4 grid). */
    public enum Mat {
        CLAY(0, 0),
        BARK(1, 0),
        SAKURA(2, 0),
        LEAVES(3, 0),
        STEEL(0, 1),
        CRIMSON_METAL(1, 1),
        CRYSTAL(2, 1),
        GOLD(3, 1),
        WOLF_FUR(0, 2),
        BUNNY_FUR(1, 2),
        CLOTH(2, 2),
        LACQUER(3, 2),
        ABYSS(0, 3),
        STONE(1, 3),
        RUNE_CYAN(2, 3),
        RUNE_VIOLET(3, 3);

        public final float u0, v0, u1, v1;
        Mat(int tx, int ty) {
            float pad = 0.004f; // avoid bleeding across tile seams
            this.u0 = tx * 0.25f + pad;
            this.v0 = ty * 0.25f + pad;
            this.u1 = (tx + 1) * 0.25f - pad;
            this.v1 = (ty + 1) * 0.25f - pad;
        }
    }

    /** 3-tier anime cel-shading ramp aligned to an upper-front directional key light. */
    private static float celShade(float nx, float ny, float nz) {
        float dot = nx * 0.34f + ny * 0.78f + nz * 0.30f;
        if (dot > 0.52f) return 1.08f;      // bright key band
        if (dot > 0.05f) return 0.90f;      // clean midtone
        if (dot > -0.35f) return 0.68f;     // cool shadow band
        return 0.52f;                       // deep core shadow
    }

    public static void quadEntity(VertexConsumer vc, PoseStack ps,
                                  float x1, float y1, float z1,
                                  float x2, float y2, float z2,
                                  float x3, float y3, float z3,
                                  float x4, float y4, float z4,
                                  float nx, float ny, float nz,
                                  float u1, float v1, float u2, float v2,
                                  float u3, float v3, float u4, float v4,
                                  int argb, int light, int overlay) {
        Matrix4f m = ps.last().pose();
        Matrix3f nm = ps.last().normal();
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        float shade = celShade(nx, ny, nz);
        int sr = Math.min(255, (int) (r * shade));
        int sg = Math.min(255, (int) (g * shade));
        int sb = Math.min(255, (int) (b * shade));
        vc.vertex(m, x1, y1, z1).color(sr, sg, sb, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(sr, sg, sb, a).uv(u2, v2).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(sr, sg, sb, a).uv(u3, v3).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(sr, sg, sb, a).uv(u4, v4).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
    }

    public static void quadEntityMat(VertexConsumer vc, PoseStack ps,
                                     float x1, float y1, float z1,
                                     float x2, float y2, float z2,
                                     float x3, float y3, float z3,
                                     float x4, float y4, float z4,
                                     float nx, float ny, float nz,
                                     Mat mat, int argb, int light, int overlay) {
        quadEntity(vc, ps, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4,
            nx, ny, nz, mat.u0, mat.v0, mat.u1, mat.v0, mat.u1, mat.v1, mat.u0, mat.v1,
            argb, light, overlay);
    }

    /** Backwards-compatible overload using CLAY tile. */
    public static void quadEntity(VertexConsumer vc, PoseStack ps,
                                  float x1, float y1, float z1,
                                  float x2, float y2, float z2,
                                  float x3, float y3, float z3,
                                  float x4, float y4, float z4,
                                  float nx, float ny, float nz,
                                  int argb, int light, int overlay) {
        quadEntityMat(vc, ps, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4,
            nx, ny, nz, Mat.CLAY, argb, light, overlay);
    }

    public static void ellipsoid(VertexConsumer vc, PoseStack ps,
                                 float cx, float cy, float cz,
                                 float rx, float ry, float rz,
                                 int stacks, int slices, int argb, Mat mat, int light, int overlay) {
        float du = mat.u1 - mat.u0;
        float dv = mat.v1 - mat.v0;
        for (int i = 0; i < stacks; i++) {
            float t0 = (float) i / stacks;
            float t1 = (float) (i + 1) / stacks;
            double phi0 = Math.PI * (-0.5 + t0);
            double phi1 = Math.PI * (-0.5 + t1);
            float y0 = (float) Math.sin(phi0), y1 = (float) Math.sin(phi1);
            float r0 = (float) Math.cos(phi0), r1 = (float) Math.cos(phi1);
            float v0 = mat.v0 + dv * t0;
            float v1 = mat.v0 + dv * t1;
            for (int j = 0; j < slices; j++) {
                float s0f = (float) j / slices;
                float s1f = (float) (j + 1) / slices;
                double th0 = 2.0 * Math.PI * s0f;
                double th1 = 2.0 * Math.PI * s1f;
                float c0 = (float) Math.cos(th0), s0 = (float) Math.sin(th0);
                float c1 = (float) Math.cos(th1), s1 = (float) Math.sin(th1);
                float x1 = cx + rx * r0 * c0, z1 = cz + rz * r0 * s0;
                float x2 = cx + rx * r0 * c1, z2 = cz + rz * r0 * s1;
                float x3 = cx + rx * r1 * c1, z3 = cz + rz * r1 * s1;
                float x4 = cx + rx * r1 * c0, z4 = cz + rz * r1 * s0;
                float ny = (y0 + y1) * 0.5f;
                float nx = ((c0 + c1) * 0.5f) * ((r0 + r1) * 0.5f);
                float nz = ((s0 + s1) * 0.5f) * ((r0 + r1) * 0.5f);
                float u0 = mat.u0 + du * s0f;
                float u1 = mat.u0 + du * s1f;
                quadEntity(vc, ps,
                    x1, cy + ry * y0, z1,
                    x2, cy + ry * y0, z2,
                    x3, cy + ry * y1, z3,
                    x4, cy + ry * y1, z4,
                    nx, ny, nz,
                    u0, v0, u1, v0, u1, v1, u0, v1,
                    argb, light, overlay);
            }
        }
    }

    public static void ellipsoid(VertexConsumer vc, PoseStack ps,
                                 float cx, float cy, float cz,
                                 float rx, float ry, float rz,
                                 int stacks, int slices, int argb, int light, int overlay) {
        ellipsoid(vc, ps, cx, cy, cz, rx, ry, rz, stacks, slices, argb, Mat.CLAY, light, overlay);
    }

    public static void box(VertexConsumer vc, PoseStack ps,
                           float cx, float cy, float cz,
                           float hx, float hy, float hz,
                           int argb, Mat mat, int light, int overlay) {
        float x0 = cx - hx, x1 = cx + hx;
        float y0 = cy - hy, y1 = cy + hy;
        float z0 = cz - hz, z1 = cz + hz;
        quadEntityMat(vc, ps, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, mat, argb, light, overlay);
        quadEntityMat(vc, ps, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, mat, argb, light, overlay);
        quadEntityMat(vc, ps, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, mat, argb, light, overlay);
        quadEntityMat(vc, ps, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, mat, argb, light, overlay);
        quadEntityMat(vc, ps, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, mat, argb, light, overlay);
        quadEntityMat(vc, ps, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, mat, argb, light, overlay);
    }

    public static void taperedTube(VertexConsumer vc, PoseStack ps,
                                   Vector3f p0, Vector3f p1,
                                   float r0, float r1, int sides,
                                   int argb, Mat mat, int light, int overlay) {
        Vector3f axis = new Vector3f(p1).sub(p0);
        float len = axis.length();
        if (len < 1e-4f) return;
        axis.div(len);
        Vector3f ref = Math.abs(axis.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f u = new Vector3f(axis).cross(ref).normalize();
        Vector3f v = new Vector3f(axis).cross(u).normalize();
        float du = mat.u1 - mat.u0;
        for (int i = 0; i < sides; i++) {
            float f0 = (float) i / sides;
            float f1 = (float) (i + 1) / sides;
            double a0 = 2.0 * Math.PI * f0;
            double a1 = 2.0 * Math.PI * f1;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            Vector3f n0 = new Vector3f(u).mul(c0).add(new Vector3f(v).mul(s0));
            Vector3f n1 = new Vector3f(u).mul(c1).add(new Vector3f(v).mul(s1));
            Vector3f nm = new Vector3f(n0).add(n1).normalize();
            Vector3f q1 = new Vector3f(p0).add(new Vector3f(n0).mul(r0));
            Vector3f q2 = new Vector3f(p0).add(new Vector3f(n1).mul(r0));
            Vector3f q3 = new Vector3f(p1).add(new Vector3f(n1).mul(r1));
            Vector3f q4 = new Vector3f(p1).add(new Vector3f(n0).mul(r1));
            float u0 = mat.u0 + du * f0;
            float u1 = mat.u0 + du * f1;
            quadEntity(vc, ps,
                q1.x, q1.y, q1.z, q2.x, q2.y, q2.z, q3.x, q3.y, q3.z, q4.x, q4.y, q4.z,
                nm.x, nm.y, nm.z,
                u0, mat.v0, u1, mat.v0, u1, mat.v1, u0, mat.v1,
                argb, light, overlay);
        }
    }

    public static void taperedTube(VertexConsumer vc, PoseStack ps,
                                   Vector3f p0, Vector3f p1,
                                   float r0, float r1, int sides,
                                   int argb, int light, int overlay) {
        taperedTube(vc, ps, p0, p1, r0, r1, sides, argb, Mat.CLAY, light, overlay);
    }

    public static void bezierCurveTube(VertexConsumer vc, PoseStack ps,
                                       Vector3f p0, Vector3f p1, Vector3f p2,
                                       float r0, float r2, int segs, int sides,
                                       int argb, Mat mat, int light, int overlay) {
        Vector3f prev = new Vector3f(p0);
        for (int i = 1; i <= segs; i++) {
            float t = (float) i / segs;
            float it = 1f - t;
            Vector3f cur = new Vector3f(
                it * it * p0.x + 2 * it * t * p1.x + t * t * p2.x,
                it * it * p0.y + 2 * it * t * p1.y + t * t * p2.y,
                it * it * p0.z + 2 * it * t * p1.z + t * t * p2.z
            );
            float ra = r0 + (r2 - r0) * ((float) (i - 1) / segs);
            float rb = r0 + (r2 - r0) * t;
            taperedTube(vc, ps, prev, cur, ra, rb, sides, argb, mat, light, overlay);
            prev = cur;
        }
    }

    public static void bezierCurveTube(VertexConsumer vc, PoseStack ps,
                                       Vector3f p0, Vector3f p1, Vector3f p2,
                                       float r0, float r2, int segs, int sides,
                                       int argb, int light, int overlay) {
        bezierCurveTube(vc, ps, p0, p1, p2, r0, r2, segs, sides, argb, Mat.CLAY, light, overlay);
    }

    public static void arch(VertexConsumer vc, PoseStack ps,
                            float rx, float ry, float thickness,
                            int segs, int sides, int argb, Mat mat, int light, int overlay) {
        Vector3f prev = new Vector3f(-rx, 0, 0);
        for (int i = 1; i <= segs; i++) {
            double ang = Math.PI * i / segs;
            Vector3f cur = new Vector3f((float) (-Math.cos(ang) * rx), (float) (Math.sin(ang) * ry), 0);
            taperedTube(vc, ps, prev, cur, thickness, thickness, sides, argb, mat, light, overlay);
            prev = cur;
        }
    }

    public static void arch(VertexConsumer vc, PoseStack ps,
                            float rx, float ry, float thickness,
                            int segs, int sides, int argb, int light, int overlay) {
        arch(vc, ps, rx, ry, thickness, segs, sides, argb, Mat.STONE, light, overlay);
    }

    public static void ring(VertexConsumer vc, PoseStack ps,
                            float rx, float ry, float thickness,
                            int segs, int sides, int argb, Mat mat, int light, int overlay) {
        Vector3f prev = new Vector3f(rx, 0, 0);
        for (int i = 1; i <= segs; i++) {
            double ang = 2.0 * Math.PI * i / segs;
            Vector3f cur = new Vector3f((float) (Math.cos(ang) * rx), (float) (Math.sin(ang) * ry), 0);
            taperedTube(vc, ps, prev, cur, thickness, thickness, sides, argb, mat, light, overlay);
            prev = cur;
        }
    }

    /** Flat diamond-section double-beveled anime blade sweeping along a quadratic curve. */
    public static void beveledBlade(VertexConsumer vc, PoseStack ps,
                                    Vector3f p0, Vector3f p1, Vector3f p2,
                                    float wBase, float wMid, float thick,
                                    int segs, int spineArgb, int edgeArgb,
                                    Mat mat, int light, int overlay) {
        Vector3f prevC = new Vector3f(p0);
        float prevW = wBase;
        float prevT = thick;
        for (int i = 1; i <= segs; i++) {
            float t = (float) i / segs;
            float it = 1f - t;
            Vector3f curC = new Vector3f(
                it * it * p0.x + 2 * it * t * p1.x + t * t * p2.x,
                it * it * p0.y + 2 * it * t * p1.y + t * t * p2.y,
                it * it * p0.z + 2 * it * t * p1.z + t * t * p2.z
            );
            // Smooth swell near mid-blade then taper to razor tip
            float w = t < 0.5f
                ? wBase + (wMid - wBase) * (t * 2f)
                : wMid * (1f - (t - 0.5f) * 1.92f);
            float th = thick * (1f - t * 0.85f);
            // Four faces forming crisp diamond cross-section (spine -X, edge +X, faces +Z/-Z)
            float x0b = prevC.x - prevW * 0.35f, x0e = prevC.x + prevW * 0.65f;
            float x1b = curC.x - w * 0.35f, x1e = curC.x + w * 0.65f;
            // Front bevel (spine -> ridge)
            quadEntityMat(vc, ps, x0b, prevC.y, prevC.z, prevC.x, prevC.y, prevC.z + prevT,
                curC.x, curC.y, curC.z + th, x1b, curC.y, curC.z, -0.35f, 0.1f, 0.9f, mat, spineArgb, light, overlay);
            // Front bevel (ridge -> keen edge)
            quadEntityMat(vc, ps, prevC.x, prevC.y, prevC.z + prevT, x0e, prevC.y, prevC.z,
                x1e, curC.y, curC.z, curC.x, curC.y, curC.z + th, 0.45f, 0.15f, 0.88f, mat, edgeArgb, light, overlay);
            // Back bevel (spine -> ridge)
            quadEntityMat(vc, ps, prevC.x, prevC.y, prevC.z - prevT, x0b, prevC.y, prevC.z,
                x1b, curC.y, curC.z, curC.x, curC.y, curC.z - th, -0.35f, 0.1f, -0.9f, mat, spineArgb, light, overlay);
            // Back bevel (ridge -> keen edge)
            quadEntityMat(vc, ps, x0e, prevC.y, prevC.z, prevC.x, prevC.y, prevC.z - prevT,
                curC.x, curC.y, curC.z - th, x1e, curC.y, curC.z, 0.45f, 0.15f, -0.88f, mat, edgeArgb, light, overlay);
            prevC = curC;
            prevW = w;
            prevT = th;
        }
    }

    public static void crescentBlade(VertexConsumer vc, PoseStack ps,
                                     float innerR, float width, float thickness,
                                     float startAng, float endAng, int segs,
                                     int argb, Mat mat, int light, int overlay) {
        for (int i = 0; i < segs; i++) {
            float t0 = (float) i / segs;
            float t1 = (float) (i + 1) / segs;
            float a0 = startAng + (endAng - startAng) * t0;
            float a1 = startAng + (endAng - startAng) * t1;
            float w0 = width * (float) Math.sin(t0 * Math.PI);
            float w1 = width * (float) Math.sin(t1 * Math.PI);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float ix0 = c0 * innerR, iy0 = s0 * innerR;
            float ox0 = c0 * (innerR + w0), oy0 = s0 * (innerR + w0);
            float ix1 = c1 * innerR, iy1 = s1 * innerR;
            float ox1 = c1 * (innerR + w1), oy1 = s1 * (innerR + w1);
            quadEntityMat(vc, ps, ix0, iy0, thickness, ox0, oy0, 0f, ox1, oy1, 0f, ix1, iy1, thickness, 0, 0, 1, mat, argb, light, overlay);
            quadEntityMat(vc, ps, ox0, oy0, 0f, ix0, iy0, -thickness, ix1, iy1, -thickness, ox1, oy1, 0f, 0, 0, -1, mat, argb, light, overlay);
            quadEntityMat(vc, ps, ix0, iy0, -thickness, ix0, iy0, thickness, ix1, iy1, thickness, ix1, iy1, -thickness, -c0, -s0, 0, mat, argb, light, overlay);
        }
    }

    public static void crescentBlade(VertexConsumer vc, PoseStack ps,
                                     float innerR, float width, float thickness,
                                     float startAng, float endAng, int segs,
                                     int argb, int light, int overlay) {
        crescentBlade(vc, ps, innerR, width, thickness, startAng, endAng, segs, argb, Mat.STEEL, light, overlay);
    }

    /** Unlit colored quad helper for VFX / terrain ribbons. */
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

    /** Textured colored quad for clay terrain skin. */
    public static void quadTexColor(VertexConsumer vc, Matrix4f m,
                                    float x1, float y1, float z1, float u1, float v1,
                                    float x2, float y2, float z2, float u2, float v2,
                                    float x3, float y3, float z3, float u3, float v3,
                                    float x4, float y4, float z4, float u4, float v4,
                                    int r, int g, int b, int a) {
        vc.vertex(m, x1, y1, z1).uv(u1, v1).color(r, g, b, a).endVertex();
        vc.vertex(m, x2, y2, z2).uv(u2, v2).color(r, g, b, a).endVertex();
        vc.vertex(m, x3, y3, z3).uv(u3, v3).color(r, g, b, a).endVertex();
        vc.vertex(m, x4, y4, z4).uv(u4, v4).color(r, g, b, a).endVertex();
    }

    /** Simple anime ink outline box shell drawn with slightly inverted culling/dark color. */
    public static void animeEye(VertexConsumer vc, PoseStack ps,
                                float x, float y, float z, float size,
                                int irisArgb, int light, int overlay) {
        // Sclera (bright white)
        ellipsoid(vc, ps, x, y, z, size, size * 1.15f, size * 0.45f, 4, 6, 0xFFFDFEFF, Mat.CLAY, 0xF000F0, overlay);
        // Iris
        ellipsoid(vc, ps, x, y - size * 0.06f, z + size * 0.25f, size * 0.65f, size * 0.78f, size * 0.30f, 4, 6, irisArgb, Mat.CLAY, 0xF000F0, overlay);
        // Dark pupil
        ellipsoid(vc, ps, x, y - size * 0.08f, z + size * 0.42f, size * 0.30f, size * 0.40f, size * 0.16f, 3, 5, 0xFF141824, Mat.CLAY, 0xF000F0, overlay);
        // Anime specular sparkle highlight
        ellipsoid(vc, ps, x - size * 0.22f, y + size * 0.32f, z + size * 0.48f, size * 0.22f, size * 0.22f, size * 0.10f, 3, 4, 0xFFFFFFFF, Mat.CLAY, 0xF000F0, overlay);
    }

    private SLFMeshLib() {}
}
