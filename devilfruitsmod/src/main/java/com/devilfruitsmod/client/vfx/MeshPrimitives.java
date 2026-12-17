package com.devilfruitsmod.client.vfx;

import com.devilfruitsmod.DevilFruitsMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Random;

/**
 * Smooth, non-blocky, anime cel-shaded 3D procedural geometry primitives.
 * Eliminates flat/blocky Minecraft cubes on rubber arms, giant Haki fists,
 * open palms, inflated legs/feet, shockwave rings, Hagoromo cloud scarves,
 * fire ribbons, razor lightning bolts, and 3D comic impact stars.
 */
public final class MeshPrimitives {
    public static final ResourceLocation WHITE_TEX =
            new ResourceLocation(DevilFruitsMod.MOD_ID, "textures/vfx/white.png");

    // Warm sunlit upper-front-left anime key light direction
    private static final float LX = 0.45f;
    private static final float LY = 0.78f;
    private static final float LZ = 0.43f;

    public static int rOf(int argb) { return (argb >> 16) & 0xFF; }
    public static int gOf(int argb) { return (argb >> 8) & 0xFF; }
    public static int bOf(int argb) { return argb & 0xFF; }

    public static int lerpColor(int c1, int c2, float t) {
        t = Mth.clamp(t, 0f, 1f);
        int r = (int) (rOf(c1) + (rOf(c2) - rOf(c1)) * t);
        int g = (int) (gOf(c1) + (gOf(c2) - gOf(c1)) * t);
        int b = (int) (bOf(c1) + (bOf(c2) - bOf(c1)) * t);
        return (r << 16) | (g << 8) | b;
    }

    /** Crisp 3-step anime cel-shading multiplier with optional glossy crimson Haki specular tint. */
    private static void emitShadedVertex(VertexConsumer vc, Matrix4f mat, Matrix3f nmat,
                                         float x, float y, float z,
                                         float nx, float ny, float nz,
                                         int baseRgb, int rimRgb, int alpha, boolean glossy) {
        float ndotl = nx * LX + ny * LY + nz * LZ;
        float shade;
        if (ndotl > 0.58f) {
            shade = 1.12f;
        } else if (ndotl > 0.08f) {
            shade = 0.94f;
        } else if (ndotl > -0.35f) {
            shade = 0.68f;
        } else {
            shade = 0.48f;
        }
        int rgb = baseRgb;
        if (glossy && ndotl > 0.68f) {
            rgb = lerpColor(baseRgb, 0xFFF4DCE4, 0.48f);
        } else if (ndotl < -0.18f && rimRgb != baseRgb) {
            rgb = lerpColor(baseRgb, rimRgb, Mth.clamp((-ndotl - 0.18f) * 1.15f, 0f, 0.72f));
        }
        int r = Mth.clamp((int) (rOf(rgb) * shade), 0, 255);
        int g = Mth.clamp((int) (gOf(rgb) * shade), 0, 255);
        int b = Mth.clamp((int) (bOf(rgb) * shade), 0, 255);
        vc.vertex(mat, x, y, z)
                .color(r, g, b, Mth.clamp(alpha, 0, 255))
                .uv(0.5f, 0.5f)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(nmat, nx, ny, nz)
                .endVertex();
    }

    public static void emitAdditiveVertex(VertexConsumer vc, Matrix4f mat,
                                          float x, float y, float z,
                                          int rgb, int alpha) {
        vc.vertex(mat, x, y, z)
                .color(rOf(rgb), gOf(rgb), bOf(rgb), Mth.clamp(alpha, 0, 255))
                .endVertex();
    }

    public static Vec3[] basis(Vec3 forward) {
        Vec3 f = forward.lengthSqr() > 1e-6 ? forward.normalize() : new Vec3(0, 0, 1);
        Vec3 ref = Math.abs(f.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 r = f.cross(ref).normalize();
        Vec3 u = r.cross(f).normalize();
        return new Vec3[]{r, u, f};
    }

    /** Smooth lathed ellipsoid (zero boxy edges!) oriented along (right, up, fwd). */
    public static void drawEllipsoid(VertexConsumer vc, PoseStack ps,
                                     Vec3 center, Vec3 right, Vec3 up, Vec3 fwd,
                                     float rx, float ry, float rz,
                                     int stacks, int slices,
                                     int baseRgb, int rimRgb, int alpha, boolean glossy) {
        Matrix4f mat = ps.last().pose();
        Matrix3f nmat = ps.last().normal();
        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (v0 - 0.5f) * Mth.PI;
            float phi1 = (v1 - 0.5f) * Mth.PI;
            float cp0 = Mth.cos(phi0), sp0 = Mth.sin(phi0);
            float cp1 = Mth.cos(phi1), sp1 = Mth.sin(phi1);
            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = u0 * Mth.TWO_PI;
                float th1 = u1 * Mth.TWO_PI;
                emitEllipPt(vc, mat, nmat, center, right, up, fwd, rx, ry, rz, cp0 * Mth.cos(th0), sp0, cp0 * Mth.sin(th0), baseRgb, rimRgb, alpha, glossy);
                emitEllipPt(vc, mat, nmat, center, right, up, fwd, rx, ry, rz, cp1 * Mth.cos(th0), sp1, cp1 * Mth.sin(th0), baseRgb, rimRgb, alpha, glossy);
                emitEllipPt(vc, mat, nmat, center, right, up, fwd, rx, ry, rz, cp1 * Mth.cos(th1), sp1, cp1 * Mth.sin(th1), baseRgb, rimRgb, alpha, glossy);
                emitEllipPt(vc, mat, nmat, center, right, up, fwd, rx, ry, rz, cp0 * Mth.cos(th1), sp0, cp0 * Mth.sin(th1), baseRgb, rimRgb, alpha, glossy);
            }
        }
    }

    private static void emitEllipPt(VertexConsumer vc, Matrix4f mat, Matrix3f nmat,
                                    Vec3 c, Vec3 r, Vec3 u, Vec3 f,
                                    float rx, float ry, float rz,
                                    float lx, float ly, float lz,
                                    int baseRgb, int rimRgb, int alpha, boolean glossy) {
        float px = (float) (c.x + r.x * lx * rx + u.x * ly * ry + f.x * lz * rz);
        float py = (float) (c.y + r.y * lx * rx + u.y * ly * ry + f.y * lz * rz);
        float pz = (float) (c.z + r.z * lx * rx + u.z * ly * ry + f.z * lz * rz);
        float nx = (float) (r.x * lx + u.x * ly + f.x * lz);
        float ny = (float) (r.y * lx + u.y * ly + f.y * lz);
        float nz = (float) (r.z * lx + u.z * ly + f.z * lz);
        float nl = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl > 1e-5f) { nx /= nl; ny /= nl; nz /= nl; }
        emitShadedVertex(vc, mat, nmat, px, py, pz, nx, ny, nz, baseRgb, rimRgb, alpha, glossy);
    }

    /** Smooth tapered circular rubber/Haki tube from point A to point B (pinches elastically in the middle!). */
    public static void drawElasticTube(VertexConsumer vc, PoseStack ps,
                                       Vec3 a, Vec3 b, float radStart, float radMid, float radEnd,
                                       int segments, int sides,
                                       int colStart, int colEnd, int rimRgb, int alpha,
                                       boolean glossy, float twistRad) {
        Vec3 span = b.subtract(a);
        if (span.lengthSqr() < 1e-5) return;
        Vec3[] bas = basis(span);
        Vec3 r = bas[0], u = bas[1];
        Matrix4f mat = ps.last().pose();
        Matrix3f nmat = ps.last().normal();

        for (int i = 0; i < segments; i++) {
            float t0 = (float) i / segments;
            float t1 = (float) (i + 1) / segments;
            Vec3 p0 = a.lerp(b, t0);
            Vec3 p1 = a.lerp(b, t1);
            float rad0 = quadLerp(radStart, radMid, radEnd, t0);
            float rad1 = quadLerp(radStart, radMid, radEnd, t1);
            int c0 = lerpColor(colStart, colEnd, Mth.clamp((t0 - 0.35f) * 1.6f, 0f, 1f));
            int c1 = lerpColor(colStart, colEnd, Mth.clamp((t1 - 0.35f) * 1.6f, 0f, 1f));
            float tw0 = twistRad * t0;
            float tw1 = twistRad * t1;

            for (int j = 0; j < sides; j++) {
                float a0 = (float) j / sides * Mth.TWO_PI;
                float a1 = (float) (j + 1) / sides * Mth.TWO_PI;
                float rib0 = twistRad > 0.1f ? (1.0f + 0.18f * Mth.sin(a0 * 3f + tw0)) : 1.0f;
                float rib1 = twistRad > 0.1f ? (1.0f + 0.18f * Mth.sin(a1 * 3f + tw0)) : 1.0f;
                float rib2 = twistRad > 0.1f ? (1.0f + 0.18f * Mth.sin(a1 * 3f + tw1)) : 1.0f;
                float rib3 = twistRad > 0.1f ? (1.0f + 0.18f * Mth.sin(a0 * 3f + tw1)) : 1.0f;

                emitRingPt(vc, mat, nmat, p0, r, u, a0, rad0 * rib0, c0, rimRgb, alpha, glossy && t0 > 0.5f);
                emitRingPt(vc, mat, nmat, p1, r, u, a0, rad1 * rib3, c1, rimRgb, alpha, glossy && t1 > 0.5f);
                emitRingPt(vc, mat, nmat, p1, r, u, a1, rad1 * rib2, c1, rimRgb, alpha, glossy && t1 > 0.5f);
                emitRingPt(vc, mat, nmat, p0, r, u, a1, rad0 * rib1, c0, rimRgb, alpha, glossy && t0 > 0.5f);
            }
        }
    }

    private static float quadLerp(float a, float m, float b, float t) {
        float it = 1f - t;
        return it * it * a + 2f * it * t * m + t * t * b;
    }

    private static void emitRingPt(VertexConsumer vc, Matrix4f mat, Matrix3f nmat,
                                   Vec3 p, Vec3 r, Vec3 u, float ang, float rad,
                                   int rgb, int rimRgb, int alpha, boolean glossy) {
        float ca = Mth.cos(ang), sa = Mth.sin(ang);
        float nx = (float) (r.x * ca + u.x * sa);
        float ny = (float) (r.y * ca + u.y * sa);
        float nz = (float) (r.z * ca + u.z * sa);
        emitShadedVertex(vc, mat, nmat,
                (float) p.x + nx * rad, (float) p.y + ny * rad, (float) p.z + nz * rad,
                nx, ny, nz, rgb, rimRgb, alpha, glossy);
    }

    /**
     * Sculpted smooth rounded anime fist (zero Minecraft cubes!).
     * Ellipsoid palm core + 4 distinct rounded knuckle domes + tucked thumb + flared Haki wrist cuff.
     */
    public static void drawSculptedFist(VertexConsumer vc, PoseStack ps,
                                        Vec3 center, Vec3 forward, float radius,
                                        int bodyRgb, int rimRgb, int alpha,
                                        boolean haki, boolean rightHand) {
        Vec3[] bas = basis(forward);
        Vec3 r = bas[0].scale(rightHand ? 1.0 : -1.0);
        Vec3 u = bas[1];
        Vec3 f = bas[2];
        int stacks = radius > 3.0f ? 10 : (radius > 1.2f ? 8 : 6);
        int slices = radius > 3.0f ? 14 : (radius > 1.2f ? 10 : 8);

        // Main rounded palm/metacarpal mass
        drawEllipsoid(vc, ps, center, r, u, f, radius * 0.96f, radius * 0.86f, radius * 1.08f,
                stacks, slices, bodyRgb, rimRgb, alpha, haki);

        // 4 sculpted rounded knuckle domes across the front strike face
        float[] kx = {-0.54f, -0.18f, 0.18f, 0.54f};
        float[] kz = {0.72f, 0.86f, 0.84f, 0.70f};
        float[] kr = {0.34f, 0.38f, 0.37f, 0.33f};
        for (int i = 0; i < 4; i++) {
            Vec3 kp = center.add(r.scale(kx[i] * radius)).add(u.scale(0.18f * radius)).add(f.scale(kz[i] * radius));
            drawEllipsoid(vc, ps, kp, r, u, f, kr[i] * radius, kr[i] * 1.15f * radius, kr[i] * 0.95f * radius,
                    Math.max(5, stacks - 2), Math.max(6, slices - 3), bodyRgb, rimRgb, alpha, haki);
        }

        // Curled finger ridge tucked across lower front
        Vec3 fingerBar = center.add(u.scale(-0.34f * radius)).add(f.scale(0.76f * radius));
        drawEllipsoid(vc, ps, fingerBar, r, u, f, radius * 0.82f, radius * 0.38f, radius * 0.42f,
                Math.max(5, stacks - 2), Math.max(8, slices - 2), lerpColor(bodyRgb, rimRgb, 0.18f), rimRgb, alpha, haki);

        // Tucked sculpted thumb wrapping tightly across the side/bottom of the knuckles
        Vec3 thumbPos = center.add(r.scale(-0.62f * radius)).add(u.scale(-0.46f * radius)).add(f.scale(0.48f * radius));
        Vec3 thumbFwd = r.scale(0.72).add(f.scale(0.55)).add(u.scale(-0.22)).normalize();
        Vec3[] tb = basis(thumbFwd);
        drawEllipsoid(vc, ps, thumbPos, tb[0], tb[1], tb[2], radius * 0.34f, radius * 0.30f, radius * 0.62f,
                5, 8, bodyRgb, rimRgb, alpha, haki);

        // Flared muscular Haki forearm cuff & glowing crimson flame collar ridge
        Vec3 cuff = center.add(f.scale(-radius * 0.92f));
        drawEllipsoid(vc, ps, cuff, r, u, f, radius * 0.84f, radius * 0.78f, radius * 0.56f,
                Math.max(5, stacks - 2), Math.max(8, slices - 2),
                haki ? lerpColor(bodyRgb, rimRgb, 0.25f) : bodyRgb, rimRgb, alpha, haki);
    }

    /** Sculpted broad open palm with 4 splayed smooth rounded fingers + thumb (Bazooka / Grizzly Magnum / Leo Bazooka). */
    public static void drawSculptedPalm(VertexConsumer vc, PoseStack ps,
                                        Vec3 center, Vec3 forward, float radius,
                                        int bodyRgb, int rimRgb, int alpha,
                                        boolean haki, boolean rightHand) {
        Vec3[] bas = basis(forward);
        Vec3 r = bas[0].scale(rightHand ? 1.0 : -1.0);
        Vec3 u = bas[1];
        Vec3 f = bas[2];
        drawEllipsoid(vc, ps, center, r, u, f, radius * 1.02f, radius * 1.05f, radius * 0.48f,
                7, 10, bodyRgb, rimRgb, alpha, haki);
        float[] fx = {-0.62f, -0.22f, 0.20f, 0.60f};
        float[] fl = {0.72f, 0.92f, 0.88f, 0.68f};
        for (int i = 0; i < 4; i++) {
            Vec3 fp = center.add(r.scale(fx[i] * radius)).add(u.scale((0.95f + fl[i] * 0.35f) * radius)).add(f.scale(-0.08f * radius));
            drawEllipsoid(vc, ps, fp, r, u, f, radius * 0.22f, radius * fl[i] * 0.65f, radius * 0.24f,
                    5, 6, bodyRgb, rimRgb, alpha, haki);
        }
        Vec3 tp = center.add(r.scale(-1.05f * radius)).add(u.scale(0.18f * radius));
        drawEllipsoid(vc, ps, tp, r, u, f, radius * 0.56f, radius * 0.26f, radius * 0.26f,
                5, 6, bodyRgb, rimRgb, alpha, haki);
    }

    /** Sculpted giant smooth rounded inflated foot (Giant Battle Axe / Rhino Schneider / Dawn Whip). */
    public static void drawSculptedFoot(VertexConsumer vc, PoseStack ps,
                                        Vec3 center, Vec3 forward, float radius,
                                        int bodyRgb, int rimRgb, int alpha, boolean haki) {
        Vec3[] bas = basis(forward);
        Vec3 r = bas[0], u = bas[1], f = bas[2];
        // Broad rounded sole & heel
        drawEllipsoid(vc, ps, center, r, u, f, radius * 0.82f, radius * 1.48f, radius * 0.56f,
                7, 10, bodyRgb, rimRgb, alpha, haki);
        // 5 rounded smooth toes along the top edge
        for (int i = 0; i < 5; i++) {
            float tx = -0.58f + i * 0.29f;
            float tr = (i == 0) ? 0.28f : 0.20f;
            Vec3 tp = center.add(r.scale(tx * radius)).add(u.scale(1.38f * radius)).add(f.scale(0.06f * radius));
            drawEllipsoid(vc, ps, tp, r, u, f, tr * radius, tr * 1.15f * radius, tr * 0.9f * radius,
                    4, 6, bodyRgb, rimRgb, alpha, haki);
        }
    }

    /** Smooth crisp beveled expanding shockwave ring (additive or translucent). */
    public static void drawShockRing(VertexConsumer vc, PoseStack ps,
                                     Vec3 center, Vec3 normal,
                                     float innerR, float outerR, int sides,
                                     int innerRgb, int outerRgb, int alpha, boolean additive) {
        if (outerR <= innerR + 0.005f || alpha <= 2) return;
        Vec3[] bas = basis(normal);
        Vec3 r = bas[0], u = bas[1], n = bas[2];
        Matrix4f mat = ps.last().pose();
        Matrix3f nmat = ps.last().normal();
        for (int i = 0; i < sides; i++) {
            float a0 = (float) i / sides * Mth.TWO_PI;
            float a1 = (float) (i + 1) / sides * Mth.TWO_PI;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float dx0 = (float) (r.x * c0 + u.x * s0), dy0 = (float) (r.y * c0 + u.y * s0), dz0 = (float) (r.z * c0 + u.z * s0);
            float dx1 = (float) (r.x * c1 + u.x * s1), dy1 = (float) (r.y * c1 + u.y * s1), dz1 = (float) (r.z * c1 + u.z * s1);
            float ix0 = (float) center.x + dx0 * innerR, iy0 = (float) center.y + dy0 * innerR, iz0 = (float) center.z + dz0 * innerR;
            float ox0 = (float) center.x + dx0 * outerR, oy0 = (float) center.y + dy0 * outerR, oz0 = (float) center.z + dz0 * outerR;
            float ox1 = (float) center.x + dx1 * outerR, oy1 = (float) center.y + dy1 * outerR, oz1 = (float) center.z + dz1 * outerR;
            float ix1 = (float) center.x + dx1 * innerR, iy1 = (float) center.y + dy1 * innerR, iz1 = (float) center.z + dz1 * innerR;
            if (additive) {
                emitAdditiveVertex(vc, mat, ix0, iy0, iz0, innerRgb, alpha);
                emitAdditiveVertex(vc, mat, ox0, oy0, oz0, outerRgb, 0);
                emitAdditiveVertex(vc, mat, ox1, oy1, oz1, outerRgb, 0);
                emitAdditiveVertex(vc, mat, ix1, iy1, iz1, innerRgb, alpha);
            } else {
                emitShadedVertex(vc, mat, nmat, ix0, iy0, iz0, (float) n.x, (float) n.y, (float) n.z, innerRgb, innerRgb, alpha, false);
                emitShadedVertex(vc, mat, nmat, ox0, oy0, oz0, (float) n.x, (float) n.y, (float) n.z, outerRgb, outerRgb, 0, false);
                emitShadedVertex(vc, mat, nmat, ox1, oy1, oz1, (float) n.x, (float) n.y, (float) n.z, outerRgb, outerRgb, 0, false);
                emitShadedVertex(vc, mat, nmat, ix1, iy1, iz1, (float) n.x, (float) n.y, (float) n.z, innerRgb, innerRgb, alpha, false);
            }
        }
    }

    /** Crisp supersonic tapered Mach cone. */
    public static void drawMachCone(VertexConsumer vc, PoseStack ps,
                                    Vec3 tip, Vec3 forward, float length, float baseRadius,
                                    int sides, int rgb, int alpha) {
        if (alpha <= 2) return;
        Vec3[] bas = basis(forward);
        Vec3 r = bas[0], u = bas[1], f = bas[2];
        Vec3 base = tip.subtract(f.scale(length));
        Matrix4f mat = ps.last().pose();
        for (int i = 0; i < sides; i++) {
            float a0 = (float) i / sides * Mth.TWO_PI;
            float a1 = (float) (i + 1) / sides * Mth.TWO_PI;
            Vec3 p0 = base.add(r.scale(Mth.cos(a0) * baseRadius)).add(u.scale(Mth.sin(a0) * baseRadius));
            Vec3 p1 = base.add(r.scale(Mth.cos(a1) * baseRadius)).add(u.scale(Mth.sin(a1) * baseRadius));
            emitAdditiveVertex(vc, mat, (float) tip.x, (float) tip.y, (float) tip.z, rgb, alpha);
            emitAdditiveVertex(vc, mat, (float) p0.x, (float) p0.y, (float) p0.z, rgb, 0);
            emitAdditiveVertex(vc, mat, (float) p1.x, (float) p1.y, (float) p1.z, rgb, 0);
            emitAdditiveVertex(vc, mat, (float) tip.x, (float) tip.y, (float) tip.z, rgb, alpha);
        }
    }

    /** Smooth tapered curved anime trail ribbon along a polyline of world points. */
    public static void drawRibbon(VertexConsumer vc, PoseStack ps,
                                  List<Vec3> pts, Vec3 camPos, float maxHalfWidth,
                                  int colStart, int colEnd, int alpha, boolean additive) {
        if (pts.size() < 2 || alpha <= 2) return;
        Matrix4f mat = ps.last().pose();
        Matrix3f nmat = ps.last().normal();
        int n = pts.size();
        for (int i = 0; i < n - 1; i++) {
            float t0 = (float) i / (n - 1);
            float t1 = (float) (i + 1) / (n - 1);
            Vec3 p0 = pts.get(i), p1 = pts.get(i + 1);
            Vec3 tan = p1.subtract(p0);
            if (tan.lengthSqr() < 1e-6) continue;
            Vec3 toCam = camPos.subtract(p0);
            Vec3 side = tan.cross(toCam);
            if (side.lengthSqr() < 1e-6) side = new Vec3(0, 1, 0);
            side = side.normalize();
            float w0 = maxHalfWidth * Mth.sin(t0 * Mth.PI);
            float w1 = maxHalfWidth * Mth.sin(t1 * Mth.PI);
            int c0 = lerpColor(colStart, colEnd, t0);
            int c1 = lerpColor(colStart, colEnd, t1);
            int a0 = (int) (alpha * Mth.sin(t0 * Mth.PI));
            int a1 = (int) (alpha * Mth.sin(t1 * Mth.PI));
            Vec3 l0 = p0.add(side.scale(-w0)), r0 = p0.add(side.scale(w0));
            Vec3 l1 = p1.add(side.scale(-w1)), r1 = p1.add(side.scale(w1));
            if (additive) {
                emitAdditiveVertex(vc, mat, (float) l0.x, (float) l0.y, (float) l0.z, c0, a0);
                emitAdditiveVertex(vc, mat, (float) l1.x, (float) l1.y, (float) l1.z, c1, a1);
                emitAdditiveVertex(vc, mat, (float) r1.x, (float) r1.y, (float) r1.z, c1, a1);
                emitAdditiveVertex(vc, mat, (float) r0.x, (float) r0.y, (float) r0.z, c0, a0);
            } else {
                emitShadedVertex(vc, mat, nmat, (float) l0.x, (float) l0.y, (float) l0.z, 0, 1, 0, c0, c0, a0, false);
                emitShadedVertex(vc, mat, nmat, (float) l1.x, (float) l1.y, (float) l1.z, 0, 1, 0, c1, c1, a1, false);
                emitShadedVertex(vc, mat, nmat, (float) r1.x, (float) r1.y, (float) r1.z, 0, 1, 0, c1, c1, a1, false);
                emitShadedVertex(vc, mat, nmat, (float) r0.x, (float) r0.y, (float) r0.z, 0, 1, 0, c0, c0, a0, false);
            }
        }
    }

    /** Crisp razor-thin jagged anime lightning bolt with bright outer glow and tight core. */
    public static void drawLightning(VertexConsumer vc, PoseStack ps,
                                     Vec3 a, Vec3 b, Vec3 camPos, float width, float jag,
                                     int segments, int outerRgb, int coreRgb, int alpha, long seed) {
        if (alpha <= 2) return;
        Vec3 span = b.subtract(a);
        if (span.lengthSqr() < 1e-4) return;
        Vec3[] bas = basis(span);
        Random rng = new Random(seed);
        java.util.ArrayList<Vec3> pts = new java.util.ArrayList<>(segments + 1);
        pts.add(a);
        for (int i = 1; i < segments; i++) {
            float t = (float) i / segments;
            float env = Mth.sin(t * Mth.PI);
            double ox = (rng.nextDouble() - 0.5) * 2.0 * jag * env;
            double oy = (rng.nextDouble() - 0.5) * 2.0 * jag * env;
            pts.add(a.lerp(b, t).add(bas[0].scale(ox)).add(bas[1].scale(oy)));
        }
        pts.add(b);
        drawRibbon(vc, ps, pts, camPos, width, outerRgb, outerRgb, alpha, true);
        drawRibbon(vc, ps, pts, camPos, width * 0.42f, coreRgb, coreRgb, alpha, true);
    }

    /** Crisp 5-pointed or 4-pointed comic star (for Gear 5 White Star Gun!). */
    public static void drawComicStar(VertexConsumer vc, PoseStack ps,
                                     Vec3 center, Vec3 camPos, float outerR, float innerR,
                                     int points, float spinRad, int rgb, int alpha) {
        if (alpha <= 2) return;
        Vec3 toCam = camPos.subtract(center);
        Vec3[] bas = basis(toCam);
        Vec3 r = bas[0], u = bas[1];
        Matrix4f mat = ps.last().pose();
        int total = points * 2;
        for (int i = 0; i < total; i++) {
            float a0 = spinRad + (float) i / total * Mth.TWO_PI;
            float a1 = spinRad + (float) (i + 1) / total * Mth.TWO_PI;
            float r0 = (i % 2 == 0) ? outerR : innerR;
            float r1 = ((i + 1) % 2 == 0) ? outerR : innerR;
            Vec3 p0 = center.add(r.scale(Mth.cos(a0) * r0)).add(u.scale(Mth.sin(a0) * r0));
            Vec3 p1 = center.add(r.scale(Mth.cos(a1) * r1)).add(u.scale(Mth.sin(a1) * r1));
            emitAdditiveVertex(vc, mat, (float) center.x, (float) center.y, (float) center.z, 0xFFFFFFFF, alpha);
            emitAdditiveVertex(vc, mat, (float) p0.x, (float) p0.y, (float) p0.z, rgb, alpha);
            emitAdditiveVertex(vc, mat, (float) p1.x, (float) p1.y, (float) p1.z, rgb, alpha);
            emitAdditiveVertex(vc, mat, (float) center.x, (float) center.y, (float) center.z, 0xFFFFFFFF, alpha);
        }
    }

    /** Clean scalloped puffy cel-shaded ivory cloud torus (Gear 4/5 bursts & Bajrang Gun sky halo). */
    public static void drawCloudRing(VertexConsumer vc, PoseStack ps,
                                     Vec3 center, Vec3 normal, float ringRadius, float puffRadius,
                                     int puffs, float spinRad, int colA, int colB, int alpha) {
        if (alpha <= 4) return;
        Vec3[] bas = basis(normal);
        Vec3 r = bas[0], u = bas[1], n = bas[2];
        for (int i = 0; i < puffs; i++) {
            float ang = spinRad + (float) i / puffs * Mth.TWO_PI;
            float wobble = 0.86f + 0.28f * Mth.sin(i * 2.4f + spinRad * 2f);
            Vec3 pc = center.add(r.scale(Mth.cos(ang) * ringRadius)).add(u.scale(Mth.sin(ang) * ringRadius));
            drawEllipsoid(vc, ps, pc, r, u, n,
                    puffRadius * wobble, puffRadius * wobble, puffRadius * 0.72f * wobble,
                    5, 7, colA, colB, alpha, false);
        }
    }

    private MeshPrimitives() {}
}
