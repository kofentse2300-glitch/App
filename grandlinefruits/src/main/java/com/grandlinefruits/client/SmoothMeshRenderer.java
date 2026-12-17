package com.grandlinefruits.client;

import com.grandlinefruits.GrandLineFruitsMod;
import com.grandlinefruits.ability.GearForm;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * Pure non-blocky, anime cel-shaded 3D procedural geometry renderer routed strictly through
 * Minecraft's MultiBufferSource (zero raw Tesselator/RenderSystem calls) so it is 100% safe
 * on Zalith Launcher 2 (GL4ES / Holy GL4ES / MobileGlues / Angle / Zink) and desktop shaders.
 */
public final class SmoothMeshRenderer {
    public static final ResourceLocation WHITE_TEX =
            new ResourceLocation(GrandLineFruitsMod.MOD_ID, "textures/misc/white.png");

    // Sunlit upper-front-left anime key light direction
    private static final float LX = 0.45f;
    private static final float LY = 0.78f;
    private static final float LZ = 0.43f;

    private SmoothMeshRenderer() {}

    private static int rOf(int rgb) { return (rgb >> 16) & 0xFF; }
    private static int gOf(int rgb) { return (rgb >> 8) & 0xFF; }
    private static int bOf(int rgb) { return rgb & 0xFF; }

    private static int lerpRgb(int c1, int c2, float t) {
        t = Mth.clamp(t, 0f, 1f);
        int r = (int) (rOf(c1) + (rOf(c2) - rOf(c1)) * t);
        int g = (int) (gOf(c1) + (gOf(c2) - gOf(c1)) * t);
        int b = (int) (bOf(c1) + (bOf(c2) - bOf(c1)) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static Vec3[] orthoBasis(Vec3 forward) {
        Vec3 f = forward.lengthSqr() > 1.0E-6 ? forward.normalize() : new Vec3(0, 0, 1);
        Vec3 ref = Math.abs(f.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 r = f.cross(ref);
        r = r.lengthSqr() > 1.0E-6 ? r.normalize() : new Vec3(1, 0, 0);
        Vec3 u = r.cross(f);
        u = u.lengthSqr() > 1.0E-6 ? u.normalize() : new Vec3(0, 1, 0);
        return new Vec3[]{r, u, f};
    }

    private static void emitShadedVertex(VertexConsumer vc, Matrix4f mat, Matrix3f nmat,
                                         Vec3 p, Vec3 n, int baseRgb, int rimRgb,
                                         int alpha, boolean glossy, int light) {
        float nx = (float) n.x, ny = (float) n.y, nz = (float) n.z;
        float ndotl = nx * LX + ny * LY + nz * LZ;
        float shade;
        if (ndotl > 0.56f) {
            shade = 1.12f;
        } else if (ndotl > 0.08f) {
            shade = 0.94f;
        } else if (ndotl > -0.35f) {
            shade = 0.70f;
        } else {
            shade = 0.50f;
        }
        int rgb = baseRgb;
        if (glossy && ndotl > 0.66f) {
            rgb = lerpRgb(baseRgb, 0xF5C8DE, 0.52f);
        } else if (ndotl < -0.15f && rimRgb != baseRgb) {
            rgb = lerpRgb(baseRgb, rimRgb, Mth.clamp((-ndotl - 0.15f) * 1.1f, 0f, 0.72f));
        }
        int r = Mth.clamp((int) (rOf(rgb) * shade), 0, 255);
        int g = Mth.clamp((int) (gOf(rgb) * shade), 0, 255);
        int b = Mth.clamp((int) (bOf(rgb) * shade), 0, 255);
        int a = Mth.clamp(alpha, 0, 255);
        vc.vertex(mat, (float) p.x, (float) p.y, (float) p.z)
                .color(r, g, b, a)
                .uv(0.5f, 0.5f)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(nmat, nx, ny, nz)
                .endVertex();
    }

    private static void emitAddVertex(VertexConsumer vc, Matrix4f mat, Vec3 p, int rgb, int alpha) {
        vc.vertex(mat, (float) p.x, (float) p.y, (float) p.z)
                .color(rOf(rgb), gOf(rgb), bOf(rgb), Mth.clamp(alpha, 0, 255))
                .endVertex();
    }

    /**
     * Smooth tapered rubber limb chain using parallel transport frames so curved / zig-zag
     * Culverin arms never pinch or flip normals. Emits strict QUADS via MultiBufferSource.
     */
    public static void drawSmoothLimbChain(MultiBufferSource buf, PoseStack ps, Vec3[] points,
                                           float rStart, float rEnd, int radialSegs,
                                           int baseRgb, int rimRgb, int alpha,
                                           boolean haki, int light) {
        if (buf == null || points == null || points.length < 2 || radialSegs < 3) return;
        RenderType rt = alpha >= 235
                ? RenderType.entityCutoutNoCull(WHITE_TEX)
                : RenderType.entityTranslucent(WHITE_TEX);
        VertexConsumer vc = buf.getBuffer(rt);
        Matrix4f mat = ps.last().pose();
        Matrix3f nmat = ps.last().normal();

        Vec3 prevU = null;
        Vec3 prevV = null;
        for (int s = 0; s < points.length - 1; s++) {
            Vec3 p0 = points[s];
            Vec3 p1 = points[s + 1];
            Vec3 diff = p1.subtract(p0);
            if (diff.lengthSqr() < 1.0E-6) continue;
            Vec3 axis = diff.normalize();

            float t0 = (float) s / (points.length - 1);
            float t1 = (float) (s + 1) / (points.length - 1);
            float rad0 = Mth.lerp(t0, rStart, rEnd);
            float rad1 = Mth.lerp(t1, rStart, rEnd);

            Vec3 u;
            Vec3 v;
            if (prevU == null) {
                Vec3[] b = orthoBasis(axis);
                u = b[0];
                v = b[1];
            } else {
                // Parallel transport: project previous U orthogonal to new axis
                Vec3 proj = prevU.subtract(axis.scale(prevU.dot(axis)));
                if (proj.lengthSqr() < 1.0E-6) {
                    Vec3[] b = orthoBasis(axis);
                    u = b[0];
                    v = b[1];
                } else {
                    u = proj.normalize();
                    v = axis.cross(u).normalize();
                    if (prevV != null && prevV.dot(v) < 0) v = v.scale(-1);
                }
            }
            prevU = u;
            prevV = v;

            // Optional Haki arm sleeve transition near wrist
            int segRgb = haki && t0 > 0.35f ? lerpRgb(baseRgb, rimRgb, (t0 - 0.35f) / 0.65f * 0.45f) : baseRgb;

            for (int i = 0; i < radialSegs; i++) {
                double a0 = (2.0 * Math.PI * i) / radialSegs;
                double a1 = (2.0 * Math.PI * (i + 1)) / radialSegs;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

                Vec3 n0 = u.scale(c0).add(v.scale(s0)).normalize();
                Vec3 n1 = u.scale(c1).add(v.scale(s1)).normalize();

                Vec3 q00 = p0.add(n0.scale(rad0));
                Vec3 q01 = p0.add(n1.scale(rad0));
                Vec3 q10 = p1.add(n0.scale(rad1));
                Vec3 q11 = p1.add(n1.scale(rad1));

                emitShadedVertex(vc, mat, nmat, q00, n0, segRgb, rimRgb, alpha, haki, light);
                emitShadedVertex(vc, mat, nmat, q10, n0, segRgb, rimRgb, alpha, haki, light);
                emitShadedVertex(vc, mat, nmat, q11, n1, segRgb, rimRgb, alpha, haki, light);
                emitShadedVertex(vc, mat, nmat, q01, n1, segRgb, rimRgb, alpha, haki, light);
            }
        }
    }

    /** Smooth lathed cel-shaded ellipsoid (zero boxy edges). */
    public static void drawEllipsoid(VertexConsumer vc, PoseStack ps,
                                     Vec3 center, Vec3 right, Vec3 up, Vec3 fwd,
                                     float rx, float ry, float rz,
                                     int stacks, int slices,
                                     int baseRgb, int rimRgb, int alpha, boolean glossy, int light) {
        Matrix4f mat = ps.last().pose();
        Matrix3f nmat = ps.last().normal();

        for (int st = 0; st < stacks; st++) {
            float phi0 = (float) (-Math.PI * 0.5 + Math.PI * st / stacks);
            float phi1 = (float) (-Math.PI * 0.5 + Math.PI * (st + 1) / stacks);
            float cp0 = Mth.cos(phi0), sp0 = Mth.sin(phi0);
            float cp1 = Mth.cos(phi1), sp1 = Mth.sin(phi1);

            for (int sl = 0; sl < slices; sl++) {
                float th0 = (float) (2.0 * Math.PI * sl / slices);
                float th1 = (float) (2.0 * Math.PI * (sl + 1) / slices);
                float ct0 = Mth.cos(th0), st0 = Mth.sin(th0);
                float ct1 = Mth.cos(th1), st1 = Mth.sin(th1);

                Vec3 d00 = right.scale(cp0 * ct0).add(up.scale(sp0)).add(fwd.scale(cp0 * st0));
                Vec3 d01 = right.scale(cp0 * ct1).add(up.scale(sp0)).add(fwd.scale(cp0 * st1));
                Vec3 d10 = right.scale(cp1 * ct0).add(up.scale(sp1)).add(fwd.scale(cp1 * st0));
                Vec3 d11 = right.scale(cp1 * ct1).add(up.scale(sp1)).add(fwd.scale(cp1 * st1));

                Vec3 p00 = center.add(right.scale(cp0 * ct0 * rx)).add(up.scale(sp0 * ry)).add(fwd.scale(cp0 * st0 * rz));
                Vec3 p01 = center.add(right.scale(cp0 * ct1 * rx)).add(up.scale(sp0 * ry)).add(fwd.scale(cp0 * st1 * rz));
                Vec3 p10 = center.add(right.scale(cp1 * ct0 * rx)).add(up.scale(sp1 * ry)).add(fwd.scale(cp1 * st0 * rz));
                Vec3 p11 = center.add(right.scale(cp1 * ct1 * rx)).add(up.scale(sp1 * ry)).add(fwd.scale(cp1 * st1 * rz));

                emitShadedVertex(vc, mat, nmat, p00, d00.normalize(), baseRgb, rimRgb, alpha, glossy, light);
                emitShadedVertex(vc, mat, nmat, p10, d10.normalize(), baseRgb, rimRgb, alpha, glossy, light);
                emitShadedVertex(vc, mat, nmat, p11, d11.normalize(), baseRgb, rimRgb, alpha, glossy, light);
                emitShadedVertex(vc, mat, nmat, p01, d01.normalize(), baseRgb, rimRgb, alpha, glossy, light);
            }
        }
    }

    /** Sculpted cel-shaded fist with wrist cuff, palm core, 4 articulated knuckle fingers, and thumb. */
    public static void drawSculptedFist(MultiBufferSource buf, PoseStack ps, Vec3 center, Vec3 dir,
                                        float scale, int baseRgb, int rimRgb, int alpha,
                                        boolean haki, boolean rightHand, int light) {
        RenderType rt = alpha >= 235
                ? RenderType.entityCutoutNoCull(WHITE_TEX)
                : RenderType.entityTranslucent(WHITE_TEX);
        VertexConsumer vc = buf.getBuffer(rt);
        Vec3[] b = orthoBasis(dir);
        Vec3 r = rightHand ? b[0] : b[0].scale(-1);
        Vec3 u = b[1];
        Vec3 f = b[2];

        // Wrist cuff
        drawEllipsoid(vc, ps, center.subtract(f.scale(0.32 * scale)), r, u, f,
                0.24f * scale, 0.23f * scale, 0.22f * scale, 5, 8, baseRgb, rimRgb, alpha, haki, light);
        // Main rounded palm/fist core
        drawEllipsoid(vc, ps, center, r, u, f,
                0.38f * scale, 0.34f * scale, 0.40f * scale, 7, 10, baseRgb, rimRgb, alpha, haki, light);
        // 4 articulated curled fingers across the front knuckle ridge
        for (int i = 0; i < 4; i++) {
            float lat = (i - 1.5f) * 0.16f * scale;
            Vec3 fc = center.add(r.scale(lat)).add(u.scale(0.03f * scale)).add(f.scale(0.34f * scale));
            drawEllipsoid(vc, ps, fc, r, u, f,
                    0.09f * scale, 0.15f * scale, 0.13f * scale, 4, 6, baseRgb, rimRgb, alpha, haki, light);
        }
        // Tucked thumb
        Vec3 tc = center.add(r.scale(-0.34f * scale)).add(u.scale(0.12f * scale)).add(f.scale(0.10f * scale));
        drawEllipsoid(vc, ps, tc, r, u, f,
                0.13f * scale, 0.12f * scale, 0.20f * scale, 4, 6, baseRgb, rimRgb, alpha, haki, light);
    }

    /** Sculpted broad open palm + splayed fingers for Bazooka / Grizzly Magnum / Leo Bazooka. */
    public static void drawSculptedPalm(MultiBufferSource buf, PoseStack ps, Vec3 center, Vec3 dir,
                                        float scale, int baseRgb, int rimRgb, int alpha,
                                        boolean haki, boolean rightHand, int light) {
        RenderType rt = alpha >= 235
                ? RenderType.entityCutoutNoCull(WHITE_TEX)
                : RenderType.entityTranslucent(WHITE_TEX);
        VertexConsumer vc = buf.getBuffer(rt);
        Vec3[] b = orthoBasis(dir);
        Vec3 r = rightHand ? b[0] : b[0].scale(-1);
        Vec3 u = b[1];
        Vec3 f = b[2];

        // Broad upright palm
        drawEllipsoid(vc, ps, center, r, u, f,
                0.42f * scale, 0.44f * scale, 0.18f * scale, 6, 10, baseRgb, rimRgb, alpha, haki, light);
        // 4 splayed fingers pointing upward/outward
        for (int i = 0; i < 4; i++) {
            float lat = (i - 1.5f) * 0.18f * scale;
            Vec3 fc = center.add(r.scale(lat)).add(u.scale(0.46f * scale)).add(f.scale(0.03f * scale));
            drawEllipsoid(vc, ps, fc, r, u, f,
                    0.075f * scale, 0.22f * scale, 0.08f * scale, 4, 6, baseRgb, rimRgb, alpha, haki, light);
        }
        // Splayed thumb
        Vec3 tc = center.add(r.scale(-0.44f * scale)).add(u.scale(0.08f * scale)).add(f.scale(0.05f * scale));
        drawEllipsoid(vc, ps, tc, r, u, f,
                0.18f * scale, 0.09f * scale, 0.09f * scale, 4, 6, baseRgb, rimRgb, alpha, haki, light);
    }

    /** Sculpted giant foot/heel for Whip / Giant Battle Axe / Rhino Schneider / Dawn Whip. */
    public static void drawSculptedFoot(MultiBufferSource buf, PoseStack ps, Vec3 center, Vec3 dir,
                                        float scale, int baseRgb, int rimRgb, int alpha,
                                        boolean haki, int light) {
        RenderType rt = alpha >= 235
                ? RenderType.entityCutoutNoCull(WHITE_TEX)
                : RenderType.entityTranslucent(WHITE_TEX);
        VertexConsumer vc = buf.getBuffer(rt);
        Vec3[] b = orthoBasis(dir);
        Vec3 r = b[0];
        Vec3 u = b[1];
        Vec3 f = b[2];

        // Heel + sole
        drawEllipsoid(vc, ps, center.subtract(f.scale(0.18 * scale)), r, u, f,
                0.28f * scale, 0.24f * scale, 0.26f * scale, 5, 8, baseRgb, rimRgb, alpha, haki, light);
        // Main broad forefoot
        drawEllipsoid(vc, ps, center.add(f.scale(0.14 * scale)), r, u, f,
                0.34f * scale, 0.22f * scale, 0.42f * scale, 6, 10, baseRgb, rimRgb, alpha, haki, light);
        // Rounded toes along leading edge
        for (int i = 0; i < 4; i++) {
            float lat = (i - 1.5f) * 0.14f * scale;
            Vec3 tc = center.add(r.scale(lat)).add(f.scale(0.52f * scale));
            drawEllipsoid(vc, ps, tc, r, u, f,
                    0.075f * scale, 0.10f * scale, 0.12f * scale, 4, 6, baseRgb, rimRgb, alpha, haki, light);
        }
    }

    /** Flaring Mach shockwave cone trailing a high-speed rubber strike (QUADS via RenderType.lightning). */
    public static void drawShockwaveCone(MultiBufferSource buf, PoseStack ps, Vec3 tip, Vec3 dir,
                                         float maxRadius, float length, int segs, int rgb, int alpha) {
        if (buf == null || dir.lengthSqr() < 1.0E-6 || segs < 3 || alpha <= 4) return;
        Vec3[] b = orthoBasis(dir);
        Vec3 u = b[0], v = b[1], f = b[2];

        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        Matrix4f mat = ps.last().pose();

        int rings = 5;
        for (int ring = 0; ring < rings; ring++) {
            float t0 = (float) ring / rings;
            float t1 = (float) (ring + 1) / rings;
            float rad0 = Math.max(0.03f, (float) Math.sqrt(t0) * maxRadius);
            float rad1 = (float) Math.sqrt(t1) * maxRadius;
            Vec3 c0 = tip.subtract(f.scale(t0 * length));
            Vec3 c1 = tip.subtract(f.scale(t1 * length));
            int a0 = Mth.clamp((int) (alpha * (1.0f - t0 * 0.65f)), 0, 255);
            int a1 = Mth.clamp((int) (alpha * (1.0f - t1)), 0, 255);

            for (int i = 0; i < segs; i++) {
                double ang0 = (2.0 * Math.PI * i) / segs;
                double ang1 = (2.0 * Math.PI * (i + 1)) / segs;
                float ca0 = (float) Math.cos(ang0), sa0 = (float) Math.sin(ang0);
                float ca1 = (float) Math.cos(ang1), sa1 = (float) Math.sin(ang1);

                Vec3 p00 = c0.add(u.scale(ca0 * rad0)).add(v.scale(sa0 * rad0));
                Vec3 p01 = c0.add(u.scale(ca1 * rad0)).add(v.scale(sa1 * rad0));
                Vec3 p10 = c1.add(u.scale(ca0 * rad1)).add(v.scale(sa0 * rad1));
                Vec3 p11 = c1.add(u.scale(ca1 * rad1)).add(v.scale(sa1 * rad1));

                emitAddVertex(vc, mat, p00, rgb, a0);
                emitAddVertex(vc, mat, p10, rgb, a1);
                emitAddVertex(vc, mat, p11, rgb, a1);
                emitAddVertex(vc, mat, p01, rgb, a0);
            }
        }
    }

    /** Crisp glowing shockwave ring around fist impact or transformation burst (QUADS). */
    public static void drawShockRing(MultiBufferSource buf, PoseStack ps, Vec3 center, Vec3 normal,
                                     float innerR, float outerR, int segs, int rgbInner, int rgbOuter, int alpha) {
        if (buf == null || segs < 3 || alpha <= 4) return;
        Vec3[] b = orthoBasis(normal);
        Vec3 u = b[0], v = b[1];

        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        Matrix4f mat = ps.last().pose();

        for (int i = 0; i < segs; i++) {
            double a0 = (2.0 * Math.PI * i) / segs;
            double a1 = (2.0 * Math.PI * (i + 1)) / segs;
            Vec3 d0 = u.scale(Math.cos(a0)).add(v.scale(Math.sin(a0)));
            Vec3 d1 = u.scale(Math.cos(a1)).add(v.scale(Math.sin(a1)));

            Vec3 i0 = center.add(d0.scale(innerR));
            Vec3 o0 = center.add(d0.scale(outerR));
            Vec3 i1 = center.add(d1.scale(innerR));
            Vec3 o1 = center.add(d1.scale(outerR));

            emitAddVertex(vc, mat, i0, rgbInner, alpha);
            emitAddVertex(vc, mat, o0, rgbOuter, alpha / 3);
            emitAddVertex(vc, mat, o1, rgbOuter, alpha / 3);
            emitAddVertex(vc, mat, i1, rgbInner, alpha);
        }
    }

    /** Helical flame / wind spiral ribbon wrapping along an extended strike (Red Hawk, Red Roc, Rifle). */
    public static void drawSpiralRibbon(MultiBufferSource buf, PoseStack ps, Vec3 start, Vec3 end,
                                        float radius, float turns, float phase, float width,
                                        int segs, int rgbA, int rgbB, int alpha) {
        Vec3 span = end.subtract(start);
        if (buf == null || span.lengthSqr() < 1.0E-5 || segs < 3 || alpha <= 4) return;
        Vec3[] b = orthoBasis(span);
        Vec3 u = b[0], v = b[1], f = b[2];

        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        Matrix4f mat = ps.last().pose();

        for (int i = 0; i < segs; i++) {
            float t0 = (float) i / segs;
            float t1 = (float) (i + 1) / segs;
            double a0 = phase + t0 * Math.PI * 2.0 * turns;
            double a1 = phase + t1 * Math.PI * 2.0 * turns;

            float r0 = radius * (0.4f + 0.6f * Mth.sin(t0 * Mth.PI));
            float r1 = radius * (0.4f + 0.6f * Mth.sin(t1 * Mth.PI));

            Vec3 c0 = start.lerp(end, t0).add(u.scale(Math.cos(a0) * r0)).add(v.scale(Math.sin(a0) * r0));
            Vec3 c1 = start.lerp(end, t1).add(u.scale(Math.cos(a1) * r1)).add(v.scale(Math.sin(a1) * r1));

            Vec3 off = f.scale(width * 0.5);
            int al0 = Mth.clamp((int) (alpha * Mth.sin(t0 * Mth.PI)), 0, 255);
            int al1 = Mth.clamp((int) (alpha * Mth.sin(t1 * Mth.PI)), 0, 255);
            int col0 = lerpRgb(rgbA, rgbB, t0);
            int col1 = lerpRgb(rgbA, rgbB, t1);

            emitAddVertex(vc, mat, c0.subtract(off), col0, al0);
            emitAddVertex(vc, mat, c0.add(off), col0, al0);
            emitAddVertex(vc, mat, c1.add(off), col1, al1);
            emitAddVertex(vc, mat, c1.subtract(off), col1, al1);
        }
    }

    /** Sweeping crescent arc ribbon for Whip kicks and transformation aura rings (QUADS). */
    public static void drawSweepingRibbon(MultiBufferSource buf, PoseStack ps, Vec3 center, Vec3 forward,
                                          float radius, float width, int segs, int rgb, int alpha) {
        if (buf == null || segs < 3 || alpha <= 4) return;
        Vec3 fwd = forward.lengthSqr() > 1.0E-5 ? forward.normalize() : new Vec3(0, 0, 1);
        Vec3 right = fwd.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();

        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        Matrix4f mat = ps.last().pose();

        for (int i = 0; i < segs; i++) {
            float t0 = (float) i / segs;
            float t1 = (float) (i + 1) / segs;
            double a0 = Mth.lerp(t0, -Math.PI * 0.65, Math.PI * 0.65);
            double a1 = Mth.lerp(t1, -Math.PI * 0.65, Math.PI * 0.65);
            Vec3 d0 = fwd.scale(Math.cos(a0)).add(right.scale(Math.sin(a0)));
            Vec3 d1 = fwd.scale(Math.cos(a1)).add(right.scale(Math.sin(a1)));
            int al0 = Mth.clamp((int) (alpha * Math.sin(t0 * Math.PI)), 0, 255);
            int al1 = Mth.clamp((int) (alpha * Math.sin(t1 * Math.PI)), 0, 255);
            Vec3 inner0 = center.add(d0.scale(Math.max(0.05f, radius - width)));
            Vec3 outer0 = center.add(d0.scale(radius));
            Vec3 inner1 = center.add(d1.scale(Math.max(0.05f, radius - width)));
            Vec3 outer1 = center.add(d1.scale(radius));

            emitAddVertex(vc, mat, inner0, rgb, al0 / 2);
            emitAddVertex(vc, mat, outer0, rgb, al0);
            emitAddVertex(vc, mat, outer1, rgb, al1);
            emitAddVertex(vc, mat, inner1, rgb, al1 / 2);
        }
    }

    /** Radiant Gear 5 Nika cartoon impact star burst (QUADS). */
    public static void drawStarRing(MultiBufferSource buf, PoseStack ps, Vec3 center, Vec3 dir,
                                    float radius, int points, int rgb, int alpha) {
        if (buf == null || points < 3 || alpha <= 4) return;
        Vec3[] b = orthoBasis(dir);
        Vec3 u = b[0], v = b[1];

        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        Matrix4f mat = ps.last().pose();

        int total = points * 2;
        for (int i = 0; i < total; i++) {
            double a0 = (2.0 * Math.PI * i) / total;
            double a1 = (2.0 * Math.PI * (i + 1)) / total;
            float rad0 = (i % 2 == 0) ? radius : radius * 0.42f;
            float rad1 = ((i + 1) % 2 == 0) ? radius : radius * 0.42f;
            Vec3 p0 = center.add(u.scale((float) Math.cos(a0) * rad0)).add(v.scale((float) Math.sin(a0) * rad0));
            Vec3 p1 = center.add(u.scale((float) Math.cos(a1) * rad1)).add(v.scale((float) Math.sin(a1) * rad1));

            emitAddVertex(vc, mat, center, 0xFFFFF0, alpha);
            emitAddVertex(vc, mat, p0, rgb, alpha / 2);
            emitAddVertex(vc, mat, p1, rgb, alpha / 2);
            emitAddVertex(vc, mat, center, 0xFFFFF0, alpha);
        }
    }

    /** 3D jagged Conqueror's Haki / Nika Lightning arc (cross-ribbon QUADS). */
    public static void drawLightningArc(MultiBufferSource buf, PoseStack ps, Vec3 start, Vec3 end,
                                        float thickness, float jitter, int segs,
                                        int rgbCore, int rgbGlow, int alpha, long seed) {
        Vec3 span = end.subtract(start);
        if (buf == null || span.lengthSqr() < 1.0E-5 || segs < 2 || alpha <= 4) return;
        Vec3[] b = orthoBasis(span);
        Vec3 u = b[0], v = b[1];

        Random rng = new Random(seed);
        Vec3[] pts = new Vec3[segs + 1];
        pts[0] = start;
        pts[segs] = end;
        for (int i = 1; i < segs; i++) {
            float t = (float) i / segs;
            float env = Mth.sin(t * Mth.PI);
            double ox = (rng.nextDouble() - 0.5) * 2.0 * jitter * env;
            double oy = (rng.nextDouble() - 0.5) * 2.0 * jitter * env;
            pts[i] = start.lerp(end, t).add(u.scale(ox)).add(v.scale(oy));
        }

        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        Matrix4f mat = ps.last().pose();
        for (int i = 0; i < segs; i++) {
            Vec3 p0 = pts[i], p1 = pts[i + 1];
            Vec3 wu = u.scale(thickness);
            Vec3 wv = v.scale(thickness);
            emitAddVertex(vc, mat, p0.subtract(wu), rgbGlow, alpha / 2);
            emitAddVertex(vc, mat, p0.add(wu), rgbCore, alpha);
            emitAddVertex(vc, mat, p1.add(wu), rgbCore, alpha);
            emitAddVertex(vc, mat, p1.subtract(wu), rgbGlow, alpha / 2);

            emitAddVertex(vc, mat, p0.subtract(wv), rgbGlow, alpha / 2);
            emitAddVertex(vc, mat, p0.add(wv), rgbCore, alpha);
            emitAddVertex(vc, mat, p1.add(wv), rgbCore, alpha);
            emitAddVertex(vc, mat, p1.subtract(wv), rgbGlow, alpha / 2);
        }
    }

    /**
     * Iconic Gear 5 floating white Hagoromo cloud scarf behind the player's shoulders,
     * built from smooth puffed cel-shaded cloud lobes + flowing arch!
     */
    public static void drawHagoromoCloud(MultiBufferSource buf, PoseStack ps, float timeSec, float yOffset, float scale) {
        if (buf == null) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
        int lobes = 11;
        for (int i = 0; i < lobes; i++) {
            float t = (float) i / (lobes - 1);
            double ang = Mth.lerp(t, -Math.PI * 0.85, Math.PI * 0.85);
            double rad = 0.64 * scale;
            double x = Math.sin(ang) * rad;
            double z = Math.cos(ang) * rad * 0.72 + 0.16;
            double y = yOffset + 0.22 * Math.cos(ang * 0.75) + 0.05 * Math.sin(timeSec * 4.5 + i * 0.85);
            float puffR = (0.11f + 0.03f * Mth.sin(t * Mth.PI)) * scale;
            Vec3 c = new Vec3(x, y, z);
            drawEllipsoid(vc, ps, c, new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1),
                    puffR * 1.15f, puffR * 0.95f, puffR * 1.15f, 4, 6,
                    0xFAF8FF, 0xD8D4F2, 220, false, LightTexture.FULL_BRIGHT);
        }
    }

    /** Passive form aura & transformation cutscene concentric anime rings (safe MultiBufferSource). */
    public static void drawFormAndCutsceneAura(MultiBufferSource buf, PoseStack ps, GearForm form,
                                                float timeSec, float cutsceneProgress, boolean inCutscene) {
        if (buf == null || form == null) return;
        if (form == GearForm.GEAR_5) {
            drawHagoromoCloud(buf, ps, timeSec, 1.32f, 1.0f);
        } else if (form == GearForm.GEAR_2) {
            float bob = (timeSec * 1.4f) % 1.0f;
            drawShockRing(buf, ps, new Vec3(0, 0.35 + bob * 1.35, 0), new Vec3(0, 1, 0),
                    0.52f, 0.68f, 14, 0xFFE2EE, 0xFF5588, (int) (110 * (1.0f - bob)));
        } else if (form == GearForm.GEAR_4_BOUNCE || form == GearForm.GEAR_4_SNAKE) {
            float rot = timeSec * 2.2f;
            Vec3 fwd = new Vec3(Math.sin(rot), 0, Math.cos(rot));
            drawSweepingRibbon(buf, ps, new Vec3(0, 1.0, 0), fwd,
                    0.82f, 0.16f, 14, form.getAccentColor(), 135);
        }

        if (inCutscene) {
            float p = Mth.clamp(cutsceneProgress, 0f, 1f);
            int col = form.getPrimaryColor();
            int alpha = Mth.clamp((int) (210 * Mth.sin(p * Mth.PI)), 0, 255);
            if (alpha > 4) {
                drawSweepingRibbon(buf, ps, new Vec3(0, 0.95, 0), new Vec3(0, 0, 1),
                        1.05f + p * 0.95f, 0.28f, 20, col, alpha);
                drawShockRing(buf, ps, new Vec3(0, 0.15, 0), new Vec3(0, 1, 0),
                        0.4f + p * 1.4f, 0.75f + p * 1.7f, 20, 0xFFFFFF, col, alpha);
            }
        }
    }
}
