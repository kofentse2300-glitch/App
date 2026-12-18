package com.hastemod.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.joml.Matrix4f;

public final class ClayRenderUtil {
    private ClayRenderUtil() {}

    // Crisp sunlit directional ramp for Haste's vibrant cel/clay aesthetic
    private static final float SUN_X = 0.45f;
    private static final float SUN_Y = 0.80f;
    private static final float SUN_Z = 0.38f;

    public static int r(int argb) { return (argb >> 16) & 0xFF; }
    public static int g(int argb) { return (argb >> 8) & 0xFF; }
    public static int b(int argb) { return argb & 0xFF; }
    public static int a(int argb) { return (argb >> 24) & 0xFF; }

    public static int shade(int argb, float nx, float ny, float nz) {
        float ndotl = Math.max(0.0f, nx * SUN_X + ny * SUN_Y + nz * SUN_Z);
        float factor = 0.68f + ndotl * 0.40f;
        int rr = Math.min(255, Math.max(0, Math.round(r(argb) * factor)));
        int gg = Math.min(255, Math.max(0, Math.round(g(argb) * factor)));
        int bb = Math.min(255, Math.max(0, Math.round(b(argb) * factor)));
        return (a(argb) << 24) | (rr << 16) | (gg << 8) | bb;
    }

    public static int shadeFactor(float nx, float ny, float nz) {
        float ndotl = Math.max(0.0f, nx * SUN_X + ny * SUN_Y + nz * SUN_Z);
        int v = Math.min(255, Math.max(0, Math.round((0.70f + ndotl * 0.30f) * 255.0f)));
        return (0xFF << 24) | (v << 16) | (v << 8) | v;
    }

    public static int lerpColor(int c1, int c2, float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        int aa = Math.round(a(c1) + (a(c2) - a(c1)) * t);
        int rr = Math.round(r(c1) + (r(c2) - r(c1)) * t);
        int gg = Math.round(g(c1) + (g(c2) - g(c1)) * t);
        int bb = Math.round(b(c1) + (b(c2) - b(c1)) * t);
        return (aa << 24) | (rr << 16) | (gg << 8) | bb;
    }

    // Untextured helpers (POSITION_COLOR)
    public static void addQuad(BufferBuilder buf, Matrix4f mat,
                               float x1, float y1, float z1, int c1,
                               float x2, float y2, float z2, int c2,
                               float x3, float y3, float z3, int c3,
                               float x4, float y4, float z4, int c4) {
        buf.vertex(mat, x1, y1, z1).color(r(c1), g(c1), b(c1), a(c1)).endVertex();
        buf.vertex(mat, x2, y2, z2).color(r(c2), g(c2), b(c2), a(c2)).endVertex();
        buf.vertex(mat, x3, y3, z3).color(r(c3), g(c3), b(c3), a(c3)).endVertex();
        buf.vertex(mat, x4, y4, z4).color(r(c4), g(c4), b(c4), a(c4)).endVertex();
    }

    public static void addQuadFlat(BufferBuilder buf, Matrix4f mat,
                                   float x1, float y1, float z1,
                                   float x2, float y2, float z2,
                                   float x3, float y3, float z3,
                                   float x4, float y4, float z4, int argb) {
        addQuad(buf, mat, x1, y1, z1, argb, x2, y2, z2, argb, x3, y3, z3, argb, x4, y4, z4, argb);
    }

    // Textured helpers (POSITION_TEX_COLOR)
    public static void addTexQuad(BufferBuilder buf, Matrix4f mat,
                                  float x1, float y1, float z1, float u1, float v1, int c1,
                                  float x2, float y2, float z2, float u2, float v2, int c2,
                                  float x3, float y3, float z3, float u3, float v3, int c3,
                                  float x4, float y4, float z4, float u4, float v4, int c4) {
        buf.vertex(mat, x1, y1, z1).uv(u1, v1).color(r(c1), g(c1), b(c1), a(c1)).endVertex();
        buf.vertex(mat, x2, y2, z2).uv(u2, v2).color(r(c2), g(c2), b(c2), a(c2)).endVertex();
        buf.vertex(mat, x3, y3, z3).uv(u3, v3).color(r(c3), g(c3), b(c3), a(c3)).endVertex();
        buf.vertex(mat, x4, y4, z4).uv(u4, v4).color(r(c4), g(c4), b(c4), a(c4)).endVertex();
    }

    public static void addTexBox(BufferBuilder buf, Matrix4f mat,
                                 float cx, float cy, float cz, float hx, float hy, float hz,
                                 float uvScale, int tint) {
        int top = shade(tint, 0, 1, 0);
        int bot = shade(tint, 0, -1, 0);
        int front = shade(tint, 0, 0, 1);
        int back = shade(tint, 0, 0, -1);
        int right = shade(tint, 1, 0, 0);
        int left = shade(tint, -1, 0, 0);
        float ux = hx * uvScale, uy = hy * uvScale, uz = hz * uvScale;

        addTexQuad(buf, mat, cx - hx, cy + hy, cz - hz, 0, 0, top, cx - hx, cy + hy, cz + hz, 0, uz, top, cx + hx, cy + hy, cz + hz, ux, uz, top, cx + hx, cy + hy, cz - hz, ux, 0, top);
        addTexQuad(buf, mat, cx - hx, cy - hy, cz + hz, 0, 0, bot, cx - hx, cy - hy, cz - hz, 0, uz, bot, cx + hx, cy - hy, cz - hz, ux, uz, bot, cx + hx, cy - hy, cz + hz, ux, 0, bot);
        addTexQuad(buf, mat, cx - hx, cy - hy, cz + hz, 0, uy, front, cx + hx, cy - hy, cz + hz, ux, uy, front, cx + hx, cy + hy, cz + hz, ux, 0, front, cx - hx, cy + hy, cz + hz, 0, 0, front);
        addTexQuad(buf, mat, cx + hx, cy - hy, cz - hz, 0, uy, back, cx - hx, cy - hy, cz - hz, ux, uy, back, cx - hx, cy + hy, cz - hz, ux, 0, back, cx + hx, cy + hy, cz - hz, 0, 0, back);
        addTexQuad(buf, mat, cx + hx, cy - hy, cz + hz, 0, uy, right, cx + hx, cy - hy, cz - hz, uz, uy, right, cx + hx, cy + hy, cz - hz, uz, 0, right, cx + hx, cy + hy, cz + hz, 0, 0, right);
        addTexQuad(buf, mat, cx - hx, cy - hy, cz - hz, 0, uy, left, cx - hx, cy - hy, cz + hz, uz, uy, left, cx - hx, cy + hy, cz + hz, uz, 0, left, cx - hx, cy + hy, cz - hz, 0, 0, left);
    }

    public static void addTexSphere(BufferBuilder buf, Matrix4f mat,
                                    float cx, float cy, float cz, float rx, float ry, float rz,
                                    int latSegs, int lonSegs, int tint, float uvScale, boolean unlit) {
        for (int i = 0; i < latSegs; i++) {
            float v0 = (float) i / latSegs * uvScale;
            float v1 = (float) (i + 1) / latSegs * uvScale;
            float t0 = (float) (-Math.PI * 0.5 + Math.PI * i / latSegs);
            float t1 = (float) (-Math.PI * 0.5 + Math.PI * (i + 1) / latSegs);
            float sinT0 = (float) Math.sin(t0), cosT0 = (float) Math.cos(t0);
            float sinT1 = (float) Math.sin(t1), cosT1 = (float) Math.cos(t1);

            for (int j = 0; j < lonSegs; j++) {
                float u0 = (float) j / lonSegs * uvScale;
                float u1 = (float) (j + 1) / lonSegs * uvScale;
                float p0 = (float) (Math.PI * 2.0 * j / lonSegs);
                float p1 = (float) (Math.PI * 2.0 * (j + 1) / lonSegs);
                float sinP0 = (float) Math.sin(p0), cosP0 = (float) Math.cos(p0);
                float sinP1 = (float) Math.sin(p1), cosP1 = (float) Math.cos(p1);

                float nx1 = cosT0 * cosP0, ny1 = sinT0, nz1 = cosT0 * sinP0;
                float nx2 = cosT0 * cosP1, ny2 = sinT0, nz2 = cosT0 * sinP1;
                float nx3 = cosT1 * cosP1, ny3 = sinT1, nz3 = cosT1 * sinP1;
                float nx4 = cosT1 * cosP0, ny4 = sinT1, nz4 = cosT1 * sinP0;

                int c1 = unlit ? tint : shade(tint, nx1, ny1, nz1);
                int c2 = unlit ? tint : shade(tint, nx2, ny2, nz2);
                int c3 = unlit ? tint : shade(tint, nx3, ny3, nz3);
                int c4 = unlit ? tint : shade(tint, nx4, ny4, nz4);

                addTexQuad(buf, mat,
                        cx + nx1 * rx, cy + ny1 * ry, cz + nz1 * rz, u0, v0, c1,
                        cx + nx2 * rx, cy + ny2 * ry, cz + nz2 * rz, u1, v0, c2,
                        cx + nx3 * rx, cy + ny3 * ry, cz + nz3 * rz, u1, v1, c3,
                        cx + nx4 * rx, cy + ny4 * ry, cz + nz4 * rz, u0, v1, c4);
            }
        }
    }

    public static void addTexCylinderY(BufferBuilder buf, Matrix4f mat,
                                       float cx, float yBot, float yTop, float cz,
                                       float rBot, float rTop, int segs, int tint,
                                       float uRepeat, float vRepeat, float vOffset, boolean unlit) {
        for (int i = 0; i < segs; i++) {
            float u0 = (float) i / segs * uRepeat;
            float u1 = (float) (i + 1) / segs * uRepeat;
            float a0 = (float) (Math.PI * 2.0 * i / segs);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / segs);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            int col0 = unlit ? tint : shade(tint, c0, 0.25f, s0);
            int col1 = unlit ? tint : shade(tint, c1, 0.25f, s1);

            addTexQuad(buf, mat,
                    cx + c0 * rBot, yBot, cz + s0 * rBot, u0, vOffset + vRepeat, col0,
                    cx + c1 * rBot, yBot, cz + s1 * rBot, u1, vOffset + vRepeat, col1,
                    cx + c1 * rTop, yTop, cz + s1 * rTop, u1, vOffset, col1,
                    cx + c0 * rTop, yTop, cz + s0 * rTop, u0, vOffset, col0);
        }
    }

    public static void addTexTorusZ(BufferBuilder buf, Matrix4f mat,
                                    float cx, float cy, float cz, float majorR, float minorR,
                                    int majorSegs, int tint, float vOffset, boolean unlit) {
        for (int i = 0; i < majorSegs; i++) {
            float v0 = (float) i / majorSegs * 4.0f + vOffset;
            float v1 = (float) (i + 1) / majorSegs * 4.0f + vOffset;
            float a0 = (float) (Math.PI * 2.0 * i / majorSegs);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / majorSegs);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

            float in0x = cx + c0 * (majorR - minorR), in0y = cy + s0 * (majorR - minorR);
            float out0x = cx + c0 * (majorR + minorR), out0y = cy + s0 * (majorR + minorR);
            float in1x = cx + c1 * (majorR - minorR), in1y = cy + s1 * (majorR - minorR);
            float out1x = cx + c1 * (majorR + minorR), out1y = cy + s1 * (majorR + minorR);

            int col = unlit ? tint : shade(tint, c0, s0, 0.35f);
            int rim = unlit ? lerpColor(tint, 0xFFFFFFFF, 0.25f) : shade(tint, 0, 0.6f, 0.4f);

            addTexQuad(buf, mat, in0x, in0y, cz - minorR, 0, v0, col, out0x, out0y, cz - minorR, 1, v0, col, out1x, out1y, cz - minorR, 1, v1, col, in1x, in1y, cz - minorR, 0, v1, col);
            addTexQuad(buf, mat, out0x, out0y, cz + minorR, 1, v0, col, in0x, in0y, cz + minorR, 0, v0, col, in1x, in1y, cz + minorR, 0, v1, col, out1x, out1y, cz + minorR, 1, v1, col);
            addTexQuad(buf, mat, out0x, out0y, cz - minorR, 0, v0, rim, out0x, out0y, cz + minorR, 1, v0, rim, out1x, out1y, cz + minorR, 1, v1, rim, out1x, out1y, cz - minorR, 0, v1, rim);
            addTexQuad(buf, mat, in0x, in0y, cz + minorR, 1, v0, rim, in0x, in0y, cz - minorR, 0, v0, rim, in1x, in1y, cz - minorR, 0, v1, rim, in1x, in1y, cz + minorR, 1, v1, rim);
        }
    }

    public static void addBox(BufferBuilder buf, Matrix4f mat,
                              float cx, float cy, float cz, float hx, float hy, float hz, int color) {
        int top = shade(color, 0, 1, 0);
        int bot = shade(color, 0, -1, 0);
        int front = shade(color, 0, 0, 1);
        int back = shade(color, 0, 0, -1);
        int right = shade(color, 1, 0, 0);
        int left = shade(color, -1, 0, 0);

        addQuadFlat(buf, mat, cx - hx, cy + hy, cz - hz, cx - hx, cy + hy, cz + hz, cx + hx, cy + hy, cz + hz, cx + hx, cy + hy, cz - hz, top);
        addQuadFlat(buf, mat, cx - hx, cy - hy, cz + hz, cx - hx, cy - hy, cz - hz, cx + hx, cy - hy, cz - hz, cx + hx, cy - hy, cz + hz, bot);
        addQuadFlat(buf, mat, cx - hx, cy - hy, cz + hz, cx + hx, cy - hy, cz + hz, cx + hx, cy + hy, cz + hz, cx - hx, cy + hy, cz + hz, front);
        addQuadFlat(buf, mat, cx + hx, cy - hy, cz - hz, cx - hx, cy - hy, cz - hz, cx - hx, cy + hy, cz - hz, cx + hx, cy + hy, cz - hz, back);
        addQuadFlat(buf, mat, cx + hx, cy - hy, cz + hz, cx + hx, cy - hy, cz - hz, cx + hx, cy + hy, cz - hz, cx + hx, cy + hy, cz + hz, right);
        addQuadFlat(buf, mat, cx - hx, cy - hy, cz - hz, cx - hx, cy - hy, cz + hz, cx - hx, cy + hy, cz + hz, cx - hx, cy + hy, cz - hz, left);
    }

    public static void addClaySphere(BufferBuilder buf, Matrix4f mat,
                                     float cx, float cy, float cz, float rx, float ry, float rz,
                                     int latSegs, int lonSegs, int baseColor) {
        for (int i = 0; i < latSegs; i++) {
            float t0 = (float) (-Math.PI * 0.5 + Math.PI * i / latSegs);
            float t1 = (float) (-Math.PI * 0.5 + Math.PI * (i + 1) / latSegs);
            float sinT0 = (float) Math.sin(t0), cosT0 = (float) Math.cos(t0);
            float sinT1 = (float) Math.sin(t1), cosT1 = (float) Math.cos(t1);

            for (int j = 0; j < lonSegs; j++) {
                float p0 = (float) (Math.PI * 2.0 * j / lonSegs);
                float p1 = (float) (Math.PI * 2.0 * (j + 1) / lonSegs);
                float sinP0 = (float) Math.sin(p0), cosP0 = (float) Math.cos(p0);
                float sinP1 = (float) Math.sin(p1), cosP1 = (float) Math.cos(p1);

                float nx1 = cosT0 * cosP0, ny1 = sinT0, nz1 = cosT0 * sinP0;
                float nx2 = cosT0 * cosP1, ny2 = sinT0, nz2 = cosT0 * sinP1;
                float nx3 = cosT1 * cosP1, ny3 = sinT1, nz3 = cosT1 * sinP1;
                float nx4 = cosT1 * cosP0, ny4 = sinT1, nz4 = cosT1 * sinP0;

                addQuad(buf, mat,
                        cx + nx1 * rx, cy + ny1 * ry, cz + nz1 * rz, shade(baseColor, nx1, ny1, nz1),
                        cx + nx2 * rx, cy + ny2 * ry, cz + nz2 * rz, shade(baseColor, nx2, ny2, nz2),
                        cx + nx3 * rx, cy + ny3 * ry, cz + nz3 * rz, shade(baseColor, nx3, ny3, nz3),
                        cx + nx4 * rx, cy + ny4 * ry, cz + nz4 * rz, shade(baseColor, nx4, ny4, nz4));
            }
        }
    }

    public static void addCylinderY(BufferBuilder buf, Matrix4f mat,
                                    float cx, float yBot, float yTop, float cz,
                                    float rBot, float rTop, int segs, int color, boolean unlit) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (Math.PI * 2.0 * i / segs);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / segs);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            int col0 = unlit ? color : shade(color, c0, 0.25f, s0);
            int col1 = unlit ? color : shade(color, c1, 0.25f, s1);

            addQuad(buf, mat,
                    cx + c0 * rBot, yBot, cz + s0 * rBot, col0,
                    cx + c1 * rBot, yBot, cz + s1 * rBot, col1,
                    cx + c1 * rTop, yTop, cz + s1 * rTop, col1,
                    cx + c0 * rTop, yTop, cz + s0 * rTop, col0);
        }
    }

    public static void addTorusZ(BufferBuilder buf, Matrix4f mat,
                                 float cx, float cy, float cz, float majorR, float minorR,
                                 int majorSegs, int color, boolean unlit) {
        for (int i = 0; i < majorSegs; i++) {
            float a0 = (float) (Math.PI * 2.0 * i / majorSegs);
            float a1 = (float) (Math.PI * 2.0 * (i + 1) / majorSegs);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

            float in0x = cx + c0 * (majorR - minorR), in0y = cy + s0 * (majorR - minorR);
            float out0x = cx + c0 * (majorR + minorR), out0y = cy + s0 * (majorR + minorR);
            float in1x = cx + c1 * (majorR - minorR), in1y = cy + s1 * (majorR - minorR);
            float out1x = cx + c1 * (majorR + minorR), out1y = cy + s1 * (majorR + minorR);

            int col = unlit ? color : shade(color, c0, s0, 0.3f);
            int sideCol = unlit ? lerpColor(color, 0xFFFFFFFF, 0.22f) : shade(color, 0, 0.5f, 0.5f);

            addQuadFlat(buf, mat, in0x, in0y, cz - minorR, out0x, out0y, cz - minorR, out1x, out1y, cz - minorR, in1x, in1y, cz - minorR, col);
            addQuadFlat(buf, mat, out0x, out0y, cz + minorR, in0x, in0y, cz + minorR, in1x, in1y, cz + minorR, out1x, out1y, cz + minorR, col);
            addQuadFlat(buf, mat, out0x, out0y, cz - minorR, out0x, out0y, cz + minorR, out1x, out1y, cz + minorR, out1x, out1y, cz - minorR, sideCol);
            addQuadFlat(buf, mat, in0x, in0y, cz + minorR, in0x, in0y, cz - minorR, in1x, in1y, cz - minorR, in1x, in1y, cz + minorR, sideCol);
        }
    }

    public static void addBeam(BufferBuilder buf, Matrix4f mat,
                               float x1, float y1, float z1,
                               float x2, float y2, float z2,
                               float halfW, int color) {
        addQuadFlat(buf, mat, x1 - halfW, y1, z1, x1 + halfW, y1, z1, x2 + halfW, y2, z2, x2 - halfW, y2, z2, color);
        addQuadFlat(buf, mat, x1, y1 - halfW, z1, x1, y1 + halfW, z1, x2, y2 + halfW, z2, x2, y2 - halfW, z2, color);
    }
}
