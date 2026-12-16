package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Random;

/** The Spatial Cutter: a jagged crack of white light tears across a glowing severed plane of space. */
public class CutFx extends Fx {
    private final Vec3 f, a, y = new Vec3(0, 1, 0);
    private final double phi, sin, cos;
    private final boolean hit;
    private final double[] jitter = new double[32];
    private final double[][] branch = new double[5][4];

    public CutFx(Vec3 pos, Vec3 face, double phi, boolean hit) {
        super(pos, 48);
        this.f = face;
        this.a = new Vec3(face.z, 0, -face.x);
        this.phi = phi;
        this.sin = Math.sin(phi);
        this.cos = Math.cos(phi);
        this.hit = hit;
        Random r = new Random();
        for (int i = 0; i < jitter.length; i++) jitter[i] = (r.nextDouble() - 0.5) * 0.9;
        for (double[] b : branch) {
            b[0] = r.nextDouble() * 0.8 + 0.1; // where along main crack
            b[1] = (r.nextDouble() - 0.5) * 6; // a offset
            b[2] = (r.nextDouble() - 0.5) * 6; // lambda offset
            b[3] = r.nextLong();
        }
    }

    /** point on the cut plane. aa = along hinge axis, lam = along the slanted plane height */
    private Vec3 planePoint(double aa, double lam) {
        return pos.add(f.scale(lam * sin)).add(y.scale(lam * cos)).add(a.scale(aa));
    }

    private Vec3 crack(int i, int n, float p) {
        double k = i / (double) n;
        double aa = -6 + 12 * k * p;
        double lam = 9 - 10.5 * k * p + jitter[i % jitter.length] * (1 - 0.3 * k);
        return planePoint(aa, lam);
    }

    @Override
    public void tick() {
        Random r = new Random();
        if (age == 0) {
            for (int i = 0; i < 140; i++) {
                Vec3 p = planePoint((r.nextDouble() - 0.5) * 11, -1 + r.nextDouble() * 11);
                particle(ParticleTypes.END_ROD, p, f.x * r.nextDouble() * 0.25, r.nextGaussian() * 0.05, f.z * r.nextDouble() * 0.25);
                if (i % 2 == 0) particle(ParticleTypes.REVERSE_PORTAL, p, r.nextGaussian() * 0.15, r.nextGaussian() * 0.15, r.nextGaussian() * 0.15);
            }
        }
        if (age < 8) {
            float p = ease(age / 5f);
            for (int i = 0; i < 6; i++) {
                Vec3 c = crack(r.nextInt(24), 24, p);
                particle(ParticleTypes.ELECTRIC_SPARK, c, r.nextGaussian() * 0.25, r.nextGaussian() * 0.25, r.nextGaussian() * 0.25);
            }
        }
    }

    @Override
    public void render(VertexConsumer vc, Matrix4f m, Vec3 cam, float pt) {
        float t = age + pt;
        float p = ease(t / 5f);
        float fade = t < life - 16 ? 1f : Math.max(0f, (life - t) / 16f);
        if (fade <= 0) return;
        // severed plane sheet, revealed along the hinge axis as the blade passes
        double aMax = -5.5 + 11.0 * p;
        int sheet = FxDraw.argb((int) (34 * fade), 150, 100, 255);
        int sheetBright = FxDraw.argb((int) (80 * fade), 200, 230, 255);
        Vec3 c0 = planePoint(-5.5, -1.5 / cos), c1 = planePoint(aMax, -1.5 / cos), c2 = planePoint(aMax, 12 / cos), c3 = planePoint(-5.5, 12 / cos);
        FxDraw.quad(vc, m, c0, sheet, c1, sheetBright, c2, sheetBright, c3, sheet);
        int edge = FxDraw.argb((int) (150 * fade), 140, 220, 255);
        FxDraw.ribbon(vc, m, cam, c0, c1, 0.06, edge);
        FxDraw.ribbon(vc, m, cam, c3, c2, 0.06, edge);
        FxDraw.ribbon(vc, m, cam, c0, c3, 0.06, edge);
        FxDraw.ribbon(vc, m, cam, c1, c2, 0.06, edge);

        // main crack
        int n = 24;
        int count = Math.max(2, (int) (n * p) + 1);
        Vec3[] pts = new Vec3[count];
        for (int i = 0; i < count; i++) pts[i] = crack(i, n, 1f);
        float flash = t < 3 ? 1.6f : 1f;
        FxDraw.strip(vc, m, cam, pts, count, 1.0 * flash, 0.4, FxDraw.argb((int) (55 * fade), 120, 200, 255));
        FxDraw.strip(vc, m, cam, pts, count, 0.45 * flash, 0.18, FxDraw.argb((int) (150 * fade), 170, 110, 255));
        FxDraw.strip(vc, m, cam, pts, count, 0.12, 0.05, FxDraw.argb((int) (255 * fade), 255, 255, 255));

        // hairline branches
        for (double[] b : branch) {
            if (p < b[0]) continue;
            Random r = new Random((long) b[3]);
            int bn = 7;
            Vec3[] bp = new Vec3[bn];
            Vec3 start = crack((int) (b[0] * n), n, 1f);
            for (int i = 0; i < bn; i++) {
                double k = i / (double) (bn - 1);
                bp[i] = start.add(a.scale(b[1] * k * 0.5 + (r.nextDouble() - 0.5) * 0.4))
                        .add(y.scale(b[2] * k * 0.5 + (r.nextDouble() - 0.5) * 0.4))
                        .add(f.scale((r.nextDouble() - 0.5) * 0.3));
            }
            FxDraw.strip(vc, m, cam, bp, bn, 0.08, 0.01, FxDraw.argb((int) (200 * fade), 220, 240, 255));
        }

        // blade glint flying along the crack while it opens
        if (t < 6) {
            Vec3 tip = crack(Math.min(n, (int) (n * p)), n, 1f);
            Vec3[] bu = FxDraw.basis(cam.subtract(tip));
            FxDraw.disc(vc, m, tip, bu[0], bu[1], 0.9, 16, FxDraw.argb(255, 255, 255, 255), FxDraw.argb(0, 140, 100, 255));
        }
        if (hit && t < 4) {
            Vec3[] bu = FxDraw.basis(cam.subtract(pos));
            FxDraw.disc(vc, m, pos, bu[0], bu[1], 2.2 * (1 - t / 4f), 20, FxDraw.argb(160, 220, 230, 255), FxDraw.argb(0, 140, 100, 255));
        }
    }
}
