package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Random;

/** The torn path left behind by Rift Step. */
public class TrailFx extends Fx {
    private final Vec3 to;
    private final Vec3 side1, side2;
    private final long seed = new Random().nextLong();

    public TrailFx(Vec3 from, Vec3 to) {
        super(from, 20);
        this.to = to;
        Vec3[] b = FxDraw.basis(to.subtract(from));
        this.side1 = b[0];
        this.side2 = b[1];
    }

    @Override
    public void tick() {
        if (age == 0) {
            Random r = new Random(seed);
            for (int i = 0; i < 90; i++) {
                Vec3 p = pos.add(to.subtract(pos).scale(r.nextDouble()));
                particle(ParticleTypes.END_ROD, p, r.nextGaussian() * 0.04, r.nextGaussian() * 0.04, r.nextGaussian() * 0.04);
                if (i % 3 == 0) particle(ParticleTypes.REVERSE_PORTAL, p, r.nextGaussian() * 0.1, r.nextGaussian() * 0.1, r.nextGaussian() * 0.1);
            }
        }
    }

    @Override
    public void render(VertexConsumer vc, Matrix4f m, Vec3 cam, float pt) {
        float t = age + pt;
        float fade = 1f - t / life;
        if (fade <= 0) return;
        int n = 28;
        Vec3[] pts = new Vec3[n + 1];
        Random r = new Random(seed);
        for (int i = 0; i <= n; i++) {
            double k = i / (double) n;
            double wob = Math.sin(k * 14 + t * 0.4) * 0.25 * fade * Math.sin(k * Math.PI);
            double wob2 = Math.cos(k * 11 - t * 0.3) * 0.25 * fade * Math.sin(k * Math.PI);
            Vec3 p = pos.add(to.subtract(pos).scale(k)).add(side1.scale(wob + (r.nextDouble() - 0.5) * 0.08)).add(side2.scale(wob2));
            pts[i] = p;
        }
        FxDraw.strip(vc, m, cam, pts, n + 1, 0.9 * fade, 0.9 * fade, FxDraw.argb((int) (45 * fade), 140, 90, 255));
        FxDraw.strip(vc, m, cam, pts, n + 1, 0.35 * fade, 0.35 * fade, FxDraw.argb((int) (140 * fade), 120, 220, 255));
        FxDraw.strip(vc, m, cam, pts, n + 1, 0.08, 0.08, FxDraw.argb((int) (255 * fade), 255, 255, 255));
    }
}
