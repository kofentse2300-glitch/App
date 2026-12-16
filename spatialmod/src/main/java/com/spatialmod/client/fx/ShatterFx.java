package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.spatialmod.client.ClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Space Shatter: an expanding shell of fractured space, ground shockwave and cracks hanging in the air. */
public class ShatterFx extends Fx {
    private static final List<Vec3[]> FACES = buildIcosphere(2);
    private final float maxR;
    private final Random rnd = new Random();
    private final long seed = rnd.nextLong();
    private final Vec3[] crackDirs = new Vec3[18];

    public ShatterFx(Vec3 pos, float maxR) {
        super(pos, 52);
        this.maxR = maxR;
        for (int i = 0; i < crackDirs.length; i++) {
            crackDirs[i] = new Vec3(rnd.nextGaussian(), rnd.nextGaussian() * 0.6, rnd.nextGaussian()).normalize();
        }
    }

    private static List<Vec3[]> buildIcosphere(int subdiv) {
        double t = (1 + Math.sqrt(5)) / 2;
        Vec3[] v = {
                new Vec3(-1, t, 0), new Vec3(1, t, 0), new Vec3(-1, -t, 0), new Vec3(1, -t, 0),
                new Vec3(0, -1, t), new Vec3(0, 1, t), new Vec3(0, -1, -t), new Vec3(0, 1, -t),
                new Vec3(t, 0, -1), new Vec3(t, 0, 1), new Vec3(-t, 0, -1), new Vec3(-t, 0, 1)};
        for (int i = 0; i < v.length; i++) v[i] = v[i].normalize();
        int[][] idx = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
                {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};
        List<Vec3[]> faces = new ArrayList<>();
        for (int[] f : idx) faces.add(new Vec3[]{v[f[0]], v[f[1]], v[f[2]]});
        for (int s = 0; s < subdiv; s++) {
            List<Vec3[]> next = new ArrayList<>();
            for (Vec3[] f : faces) {
                Vec3 ab = f[0].add(f[1]).normalize();
                Vec3 bc = f[1].add(f[2]).normalize();
                Vec3 ca = f[2].add(f[0]).normalize();
                next.add(new Vec3[]{f[0], ab, ca});
                next.add(new Vec3[]{f[1], bc, ab});
                next.add(new Vec3[]{f[2], ca, bc});
                next.add(new Vec3[]{ab, bc, ca});
            }
            faces = next;
        }
        return faces;
    }

    @Override
    public void tick() {
        if (age == 0) {
            Minecraft mc = Minecraft.getInstance();
            double dist = mc.player == null ? 99 : mc.player.position().distanceTo(pos);
            float near = (float) Math.max(0, 1 - dist / 40.0);
            ClientState.addShake(2.0F * near);
            ClientState.addFlash(0.8F * near);
            particle(ParticleTypes.EXPLOSION_EMITTER, pos, 0, 0, 0);
            for (int i = 0; i < 220; i++) {
                Vec3 d = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize();
                double sp = 0.5 + rnd.nextDouble() * 1.2;
                particle(i % 5 == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.END_ROD, pos.add(d), d.x * sp, d.y * sp, d.z * sp);
            }
        }
    }

    @Override
    public void render(VertexConsumer vc, Matrix4f m, Vec3 cam, float pt) {
        float t = age + pt;
        float k = ease(t / 14f);
        double r = maxR * (1 - Math.pow(1 - k, 3));
        float fade = Math.max(0f, 1f - (t / life) * (t / life));
        Random rr = new Random(seed);
        // fractured shell
        float shellFade = Math.max(0f, 1f - t / 30f);
        if (shellFade > 0) {
            for (Vec3[] f : FACES) {
                if (rr.nextFloat() < 0.4f) continue;
                Vec3 cen = f[0].add(f[1]).add(f[2]).scale(1.0 / 3.0);
                double off = 1.0 + (rr.nextDouble() - 0.5) * 0.08;
                int c0 = FxDraw.mix(FxDraw.argb(150, 120, 220, 255), FxDraw.argb(150, 190, 120, 255), rr.nextFloat());
                int col = FxDraw.scaleAlpha(c0, shellFade);
                Vec3[] p = new Vec3[3];
                for (int i = 0; i < 3; i++) p[i] = pos.add(cen.add(f[i].subtract(cen).scale(0.86)).scale(r * off));
                FxDraw.tri(vc, m, p[0], col, p[1], col, p[2], col);
                int edge = FxDraw.scaleAlpha(FxDraw.argb(230, 235, 245, 255), shellFade);
                FxDraw.ribbon(vc, m, cam, p[0], p[1], 0.05, edge);
                FxDraw.ribbon(vc, m, cam, p[1], p[2], 0.05, edge);
                FxDraw.ribbon(vc, m, cam, p[2], p[0], 0.05, edge);
            }
        }
        // ground shock ring + vertical ripple
        Vec3 ex = new Vec3(1, 0, 0), ey = new Vec3(0, 1, 0), ez = new Vec3(0, 0, 1);
        int ring = FxDraw.argb((int) (220 * fade), 220, 230, 255);
        FxDraw.arc(vc, m, cam, pos.add(0, -0.9, 0), ex, ez, r, 0, Math.PI * 2, 64, 0.5, ring);
        FxDraw.arc(vc, m, cam, pos.add(0, -0.9, 0), ex, ez, r, 0, Math.PI * 2, 64, 1.8, FxDraw.argb((int) (60 * fade), 140, 110, 255));
        FxDraw.arc(vc, m, cam, pos, ex, ez, r * 0.7, 0, Math.PI * 2, 48, 0.2, FxDraw.argb((int) (120 * shellFade), 200, 230, 255));
        // cracks in space that linger
        for (Vec3 d : crackDirs) {
            int segs = 9;
            Vec3[] pts = new Vec3[segs];
            Random cr = new Random(Double.doubleToLongBits(d.x * 1000 + d.z));
            Vec3 side = FxDraw.basis(d)[0];
            Vec3 side2 = FxDraw.basis(d)[1];
            for (int i = 0; i < segs; i++) {
                double kk = i / (double) (segs - 1);
                double dist = (0.15 + 0.85 * kk) * r * 0.95;
                pts[i] = pos.add(d.scale(dist)).add(side.scale((cr.nextDouble() - 0.5) * 0.9)).add(side2.scale((cr.nextDouble() - 0.5) * 0.9));
            }
            FxDraw.strip(vc, m, cam, pts, segs, 0.35, 0.05, FxDraw.argb((int) (70 * fade), 150, 100, 255));
            FxDraw.strip(vc, m, cam, pts, segs, 0.07, 0.015, FxDraw.argb((int) (255 * fade), 255, 255, 255));
        }
    }
}
