package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Additive-glow drawing helpers. All coordinates are world space; the matrix already contains the -camera translation. */
public final class FxDraw {
    private FxDraw() {
    }

    public static int argb(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static int scaleAlpha(int c, float k) {
        int a = (int) (((c >>> 24) & 255) * Math.max(0, k));
        return (clamp(a) << 24) | (c & 0xFFFFFF);
    }

    public static int mix(int c0, int c1, float k) {
        int a = (int) (((c0 >>> 24) & 255) * (1 - k) + ((c1 >>> 24) & 255) * k);
        int r = (int) (((c0 >> 16) & 255) * (1 - k) + ((c1 >> 16) & 255) * k);
        int g = (int) (((c0 >> 8) & 255) * (1 - k) + ((c1 >> 8) & 255) * k);
        int b = (int) ((c0 & 255) * (1 - k) + (c1 & 255) * k);
        return argb(a, r, g, b);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    public static void vtx(VertexConsumer vc, Matrix4f m, Vec3 p, int c) {
        vc.vertex(m, (float) p.x, (float) p.y, (float) p.z)
                .color((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255).endVertex();
    }

    public static void quad(VertexConsumer vc, Matrix4f m, Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc, Vec3 d, int cd) {
        vtx(vc, m, a, ca);
        vtx(vc, m, b, cb);
        vtx(vc, m, c, cc);
        vtx(vc, m, d, cd);
    }

    public static void tri(VertexConsumer vc, Matrix4f m, Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc) {
        quad(vc, m, a, ca, b, cb, c, cc, c, cc);
    }

    /** camera-facing ribbon between two points */
    public static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 a, Vec3 b, double wa, double wb, int ca, int cb) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-8) return;
        Vec3 mid = a.add(b).scale(0.5).subtract(cam);
        Vec3 side = dir.cross(mid);
        if (side.lengthSqr() < 1.0E-10) return;
        side = side.normalize();
        Vec3 sa = side.scale(wa * 0.5);
        Vec3 sb = side.scale(wb * 0.5);
        quad(vc, m, a.subtract(sa), ca, a.add(sa), ca, b.add(sb), cb, b.subtract(sb), cb);
    }

    public static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 a, Vec3 b, double w, int c) {
        ribbon(vc, m, cam, a, b, w, w, c, c);
    }

    /** polyline with width tapering from w0 to w1 */
    public static void strip(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3[] pts, int count, double w0, double w1, int c) {
        for (int i = 0; i < count - 1; i++) {
            double k0 = i / (double) Math.max(1, count - 1);
            double k1 = (i + 1) / (double) Math.max(1, count - 1);
            ribbon(vc, m, cam, pts[i], pts[i + 1], w0 + (w1 - w0) * k0, w0 + (w1 - w0) * k1, c, c);
        }
    }

    public static Vec3[] basis(Vec3 n) {
        n = n.normalize();
        Vec3 h = Math.abs(n.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 u = n.cross(h).normalize();
        Vec3 v = n.cross(u).normalize();
        return new Vec3[]{u, v};
    }

    public static Vec3 onCircle(Vec3 c, Vec3 u, Vec3 v, double r, double ang) {
        return c.add(u.scale(Math.cos(ang) * r)).add(v.scale(Math.sin(ang) * r));
    }

    public static void arc(VertexConsumer vc, Matrix4f m, Vec3 cam, Vec3 c, Vec3 u, Vec3 v, double r, double start, double len,
                           int segs, double width, int col) {
        Vec3[] pts = new Vec3[segs + 1];
        for (int i = 0; i <= segs; i++) pts[i] = onCircle(c, u, v, r, start + len * i / segs);
        strip(vc, m, cam, pts, segs + 1, width, width, col);
    }

    public static void disc(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 u, Vec3 v, double r, int segs, int centerCol, int edgeCol) {
        for (int i = 0; i < segs; i++) {
            double a0 = Math.PI * 2 * i / segs;
            double a1 = Math.PI * 2 * (i + 1) / segs;
            tri(vc, m, c, centerCol, onCircle(c, u, v, r, a0), edgeCol, onCircle(c, u, v, r, a1), edgeCol);
        }
    }
}
