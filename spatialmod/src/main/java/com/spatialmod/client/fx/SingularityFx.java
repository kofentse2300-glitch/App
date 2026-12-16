package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.spatialmod.client.ClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Random;

/** A black hole: dark core, lensed photon ring, differentially rotating accretion disc, polar jets, final collapse shockwave. */
public class SingularityFx extends Fx {
    private final int duration;
    private final float radius;
    private final Vec3 n, u, v;
    private final Random rnd = new Random();

    public SingularityFx(Vec3 pos, int duration, float radius) {
        super(pos, duration + 30);
        this.duration = duration;
        this.radius = radius;
        double tilt = Math.toRadians(22);
        this.n = new Vec3(0, Math.cos(tilt), Math.sin(tilt));
        Vec3[] b = FxDraw.basis(n);
        this.u = b[0];
        this.v = b[1];
    }

    private float size(float t) {
        if (t < duration) return ease(t / 10f);
        return Math.max(0f, 1f - (t - duration) / 6f);
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        float s = size(age);
        double dist = mc.player == null ? 99 : mc.player.position().distanceTo(pos);
        float near = (float) Math.max(0, 1 - dist / 32.0);
        if (age < duration) ClientState.addShake(0.06F * s * near + 0.22F * near * ease((age - duration + 25) / 25f));
        if (s > 0.05f) {
            for (int i = 0; i < 3; i++) {
                Vec3 d = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize();
                particle(ParticleTypes.SQUID_INK, pos.add(d.scale(0.85 * s)), 0, 0, 0);
            }
            for (int i = 0; i < 8; i++) {
                double ang = rnd.nextDouble() * Math.PI * 2;
                double r = (2 + rnd.nextDouble() * 10) * s;
                Vec3 p = FxDraw.onCircle(pos, u, v, r, ang);
                Vec3 radial = p.subtract(pos).normalize();
                Vec3 tangent = n.cross(radial).normalize();
                Vec3 vel = radial.scale(-0.16).add(tangent.scale(0.28 / Math.sqrt(Math.max(1, r * 0.4))));
                particle(i % 3 == 0 ? ParticleTypes.PORTAL : ParticleTypes.END_ROD, p, vel.x, vel.y, vel.z);
            }
        }
        if (age == duration) {
            ClientState.addShake(1.8F * near);
            ClientState.addFlash(0.9F * near);
            for (int i = 0; i < 260; i++) {
                Vec3 d = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize();
                double sp = 0.4 + rnd.nextDouble() * 1.4;
                particle(ParticleTypes.END_ROD, pos, d.x * sp, d.y * sp, d.z * sp);
            }
            particle(ParticleTypes.EXPLOSION_EMITTER, pos, 0, 0, 0);
        }
    }

    @Override
    public void render(VertexConsumer vc, Matrix4f m, Vec3 cam, float pt) {
        float t = age + pt;
        float s = size(t);
        if (s > 0.02f) {
            // accretion disc: arcs rotate faster near the core
            int rings = 16;
            for (int i = 0; i < rings; i++) {
                double k = i / (double) (rings - 1);
                double r = (1.5 + k * 5.2) * s;
                double speed = 0.9 / Math.pow(Math.max(0.6, r), 1.1);
                int hot = FxDraw.argb(230, 255, 245, 230);
                int mid = FxDraw.argb(190, 255, 170, 70);
                int cold = FxDraw.argb(140, 140, 70, 255);
                int col = k < 0.35 ? FxDraw.mix(hot, mid, (float) (k / 0.35)) : FxDraw.mix(mid, cold, (float) ((k - 0.35) / 0.65));
                for (int j = 0; j < 4; j++) {
                    double start = t * speed * 2.4 + j * Math.PI / 2 + i * 0.7;
                    FxDraw.arc(vc, m, cam, pos, u, v, r, start, 1.1 + 0.4 * Math.sin(i), 10, 0.16 * s + 0.05, col);
                    FxDraw.arc(vc, m, cam, pos, u, v, r, start, 1.1 + 0.4 * Math.sin(i), 10, 0.5 * s, FxDraw.scaleAlpha(col, 0.18f));
                }
            }
            FxDraw.disc(vc, m, pos, u, v, 7.0 * s, 40, FxDraw.argb(55, 255, 160, 80), FxDraw.argb(0, 120, 60, 255));
            // photon ring + lensing halo, always facing the camera
            Vec3[] bb = FxDraw.basis(cam.subtract(pos));
            FxDraw.arc(vc, m, cam, pos, bb[0], bb[1], 1.15 * s, 0, Math.PI * 2, 40, 0.09, FxDraw.argb(255, 255, 255, 255));
            FxDraw.arc(vc, m, cam, pos, bb[0], bb[1], 1.15 * s, 0, Math.PI * 2, 40, 0.4, FxDraw.argb(110, 255, 190, 120));
            FxDraw.arc(vc, m, cam, pos, bb[0], bb[1], 2.2 * s, 0, Math.PI * 2, 40, 0.5, FxDraw.argb(35, 160, 120, 255));
            // relativistic jets
            double jl = 8.0 * s * (0.8 + 0.2 * Math.sin(t * 0.5));
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                Vec3 tip = pos.add(n.scale(jl * sgn));
                FxDraw.ribbon(vc, m, cam, pos.add(n.scale(0.9 * s * sgn)), tip, 0.3 * s, 0.02, FxDraw.argb(200, 220, 235, 255), FxDraw.argb(0, 140, 90, 255));
                FxDraw.ribbon(vc, m, cam, pos.add(n.scale(0.9 * s * sgn)), tip, 0.9 * s, 0.05, FxDraw.argb(60, 150, 100, 255), FxDraw.argb(0, 100, 60, 255));
            }
        }
        if (t >= duration) {
            float k = t - duration;
            double r = k * 2.4;
            float a = Math.max(0f, 1f - k / 24f);
            int col = FxDraw.argb((int) (230 * a), 235, 220, 255);
            int glow = FxDraw.argb((int) (70 * a), 160, 110, 255);
            Vec3 ex = new Vec3(1, 0, 0), ey = new Vec3(0, 1, 0), ez = new Vec3(0, 0, 1);
            Vec3[][] planes = {{ex, ez}, {ex, ey}, {ez, ey}};
            for (Vec3[] pl : planes) {
                FxDraw.arc(vc, m, cam, pos, pl[0], pl[1], r, 0, Math.PI * 2, 48, 0.35, col);
                FxDraw.arc(vc, m, cam, pos, pl[0], pl[1], r, 0, Math.PI * 2, 48, 1.4, glow);
            }
        }
    }
}
