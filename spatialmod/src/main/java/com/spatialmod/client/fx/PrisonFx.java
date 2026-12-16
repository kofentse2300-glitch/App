package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Random;

/** Dimensional Prison: a lattice cube of warped space that snaps shut, hums, then shatters. */
public class PrisonFx extends Fx {
    private final int duration;
    private final double half;
    private final Random rnd = new Random();

    public PrisonFx(Vec3 pos, int duration, double half) {
        super(pos, duration + 10);
        this.duration = duration;
        this.half = half;
    }

    private Vec3 corner(int i, double h) {
        return pos.add(((i & 1) == 0 ? -h : h), ((i & 2) == 0 ? -h : h), ((i & 4) == 0 ? -h : h));
    }

    @Override
    public void tick() {
        double h = half * ease(age / 8f);
        if (age < duration && age % 2 == 0) {
            for (int i = 0; i < 3; i++) {
                Vec3 p = pos.add((rnd.nextDouble() * 2 - 1) * h, (rnd.nextBoolean() ? -h : h), (rnd.nextBoolean() ? -h : h));
                if (rnd.nextBoolean()) p = new Vec3(p.z - pos.z + pos.x, p.y, p.x - pos.x + pos.z);
                particle(ParticleTypes.END_ROD, p, rnd.nextGaussian() * 0.02, rnd.nextGaussian() * 0.02, rnd.nextGaussian() * 0.02);
            }
        }
        if (age == 0) {
            for (int i = 0; i < 80; i++) {
                Vec3 d = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize();
                particle(ParticleTypes.REVERSE_PORTAL, pos.add(d.scale(half * 0.9)), -d.x * 0.3, -d.y * 0.3, -d.z * 0.3);
            }
        }
        if (age == duration) {
            for (int i = 0; i < 260; i++) {
                Vec3 p = pos.add((rnd.nextDouble() * 2 - 1) * half, (rnd.nextDouble() * 2 - 1) * half, (rnd.nextDouble() * 2 - 1) * half);
                Vec3 d = p.subtract(pos).normalize();
                particle(i % 4 == 0 ? ParticleTypes.GLOW : ParticleTypes.END_ROD, p, d.x * 0.5, d.y * 0.5, d.z * 0.5);
            }
            com.spatialmod.client.ClientState.addFlash(0.35F);
        }
    }

    @Override
    public void render(VertexConsumer vc, Matrix4f m, Vec3 cam, float pt) {
        float t = age + pt;
        double h = half * ease(t / 8f);
        float fade = t < duration ? 1f : Math.max(0f, 1f - (t - duration) / 8f);
        if (h < 0.05 || fade <= 0) return;
        float pulse = 0.75f + 0.25f * (float) Math.sin(t * 0.25);
        int edgeCore = FxDraw.argb((int) (255 * fade), 235, 245, 255);
        int edgeGlow = FxDraw.argb((int) (90 * pulse * fade), 120, 190, 255);
        int grid = FxDraw.argb((int) (60 * pulse * fade), 130, 170, 255);
        int face = FxDraw.argb((int) (16 * fade), 150, 100, 255);

        // 12 edges
        int[][] edges = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] e : edges) {
            Vec3 a = corner(e[0], h), b = corner(e[1], h);
            FxDraw.ribbon(vc, m, cam, a, b, 0.07, edgeCore);
            FxDraw.ribbon(vc, m, cam, a, b, 0.4, edgeGlow);
        }
        // faces: translucent pane + 1-block lattice
        for (int axis = 0; axis < 3; axis++) {
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                Vec3 nrm = axis == 0 ? new Vec3(sgn, 0, 0) : axis == 1 ? new Vec3(0, sgn, 0) : new Vec3(0, 0, sgn);
                Vec3[] b = FxDraw.basis(nrm);
                Vec3 c = pos.add(nrm.scale(h));
                Vec3 p0 = c.add(b[0].scale(-h)).add(b[1].scale(-h));
                Vec3 p1 = c.add(b[0].scale(h)).add(b[1].scale(-h));
                Vec3 p2 = c.add(b[0].scale(h)).add(b[1].scale(h));
                Vec3 p3 = c.add(b[0].scale(-h)).add(b[1].scale(h));
                FxDraw.quad(vc, m, p0, face, p1, face, p2, face, p3, face);
                int lines = (int) Math.round(half * 2);
                for (int i = 1; i < lines; i++) {
                    double k = -h + 2 * h * i / lines;
                    FxDraw.ribbon(vc, m, cam, c.add(b[0].scale(k)).add(b[1].scale(-h)), c.add(b[0].scale(k)).add(b[1].scale(h)), 0.025, grid);
                    FxDraw.ribbon(vc, m, cam, c.add(b[1].scale(k)).add(b[0].scale(-h)), c.add(b[1].scale(k)).add(b[0].scale(h)), 0.025, grid);
                }
            }
        }
        // scanning plane sweeping up and down inside
        double sy = Math.sin(t * 0.12) * h;
        Vec3 s0 = pos.add(-h, sy, -h), s1 = pos.add(h, sy, -h), s2 = pos.add(h, sy, h), s3 = pos.add(-h, sy, h);
        int scan = FxDraw.argb((int) (170 * fade), 200, 230, 255);
        FxDraw.ribbon(vc, m, cam, s0, s1, 0.06, scan);
        FxDraw.ribbon(vc, m, cam, s1, s2, 0.06, scan);
        FxDraw.ribbon(vc, m, cam, s2, s3, 0.06, scan);
        FxDraw.ribbon(vc, m, cam, s3, s0, 0.06, scan);
        FxDraw.quad(vc, m, s0, FxDraw.argb((int) (22 * fade), 150, 200, 255), s1, FxDraw.argb((int) (22 * fade), 150, 200, 255),
                s2, FxDraw.argb((int) (22 * fade), 150, 200, 255), s3, FxDraw.argb((int) (22 * fade), 150, 200, 255));
        // corner nodes
        for (int i = 0; i < 8; i++) {
            Vec3 c = corner(i, h);
            Vec3[] b = FxDraw.basis(cam.subtract(c));
            FxDraw.disc(vc, m, c, b[0], b[1], 0.45 * pulse, 12, FxDraw.argb((int) (230 * fade), 255, 255, 255), FxDraw.argb(0, 120, 160, 255));
        }
    }
}
