package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Random;

/** A spinning dimensional portal ring: glowing halo, rune arcs, swirling core. */
public class RiftFx extends Fx {
    private final Vec3 u, v;
    private final Random rnd = new Random();

    public RiftFx(Vec3 pos, Vec3 normal) {
        super(pos, 28);
        Vec3[] b = FxDraw.basis(normal);
        this.u = b[0];
        this.v = b[1];
    }

    private float scale(float t) {
        float open = ease(t / 5f);
        float close = t > life - 8 ? ease((life - t) / 8f) : 1f;
        return open * close;
    }

    @Override
    public void tick() {
        float s = scale(age);
        for (int i = 0; i < 5; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2;
            Vec3 p = FxDraw.onCircle(pos, u, v, 1.6 * s, ang);
            Vec3 inward = pos.subtract(p).scale(0.12);
            particle(ParticleTypes.REVERSE_PORTAL, p, inward.x, inward.y, inward.z);
            if (i == 0) particle(ParticleTypes.END_ROD, p, rnd.nextGaussian() * 0.05, rnd.nextGaussian() * 0.05, rnd.nextGaussian() * 0.05);
        }
        if (age == 0) {
            for (int i = 0; i < 40; i++) {
                double ang = rnd.nextDouble() * Math.PI * 2;
                Vec3 out = u.scale(Math.cos(ang)).add(v.scale(Math.sin(ang)));
                particle(ParticleTypes.END_ROD, pos.add(out.scale(1.2)), out.x * 0.35, out.y * 0.35, out.z * 0.35);
            }
        }
    }

    @Override
    public void render(VertexConsumer vc, Matrix4f m, Vec3 cam, float pt) {
        float t = age + pt;
        float s = scale(t);
        if (s <= 0.01f) return;
        double R = 1.6 * s;
        int violet = FxDraw.argb(110, 130, 60, 255);
        int cyan = FxDraw.argb(170, 160, 235, 255);
        FxDraw.disc(vc, m, pos, u, v, R * 1.15, 32, violet, FxDraw.argb(0, 100, 40, 255));
        FxDraw.disc(vc, m, pos, u, v, R * 0.6, 32, FxDraw.argb(200, 230, 245, 255), FxDraw.argb(0, 120, 80, 255));
        for (int k = 0; k < 3; k++) {
            double rad = R * (1.0 - 0.17 * k);
            double rot = t * 0.16 * (k % 2 == 0 ? 1 : -1) + k * 1.7;
            for (int j = 0; j < 3; j++) {
                FxDraw.arc(vc, m, cam, pos, u, v, rad, rot + j * 2.094, 1.25, 12, 0.09 - 0.02 * k, cyan);
                FxDraw.arc(vc, m, cam, pos, u, v, rad, rot + j * 2.094, 1.25, 12, 0.3, FxDraw.argb(60, 140, 90, 255));
            }
        }
        // rune ticks
        for (int i = 0; i < 16; i++) {
            double ang = t * 0.08 + i * Math.PI * 2 / 16;
            double len = (i % 2 == 0 ? 0.35 : 0.18) * s;
            Vec3 a = FxDraw.onCircle(pos, u, v, R * 1.12, ang);
            Vec3 b = FxDraw.onCircle(pos, u, v, R * 1.12 + len, ang);
            FxDraw.ribbon(vc, m, cam, a, b, 0.05, FxDraw.argb(190, 200, 170, 255));
        }
        // swirl spokes in the core
        for (int i = 0; i < 6; i++) {
            double ang = -t * 0.3 + i * Math.PI / 3;
            Vec3 a = FxDraw.onCircle(pos, u, v, R * 0.1, ang);
            Vec3 b = FxDraw.onCircle(pos, u, v, R * 0.55, ang + 1.0);
            FxDraw.ribbon(vc, m, cam, a, b, 0.03, 0.12, FxDraw.argb(230, 255, 255, 255), FxDraw.argb(0, 150, 100, 255));
        }
    }
}
