package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public abstract class Fx {
    public int age;
    public final int life;
    public final Vec3 pos;

    protected Fx(Vec3 pos, int life) {
        this.pos = pos;
        this.life = life;
    }

    public void tick() {
    }

    public abstract void render(VertexConsumer vc, Matrix4f m, Vec3 cam, float pt);

    protected static void particle(ParticleOptions type, Vec3 p, double vx, double vy, double vz) {
        if (Minecraft.getInstance().level != null) {
            Minecraft.getInstance().level.addParticle(type, p.x, p.y, p.z, vx, vy, vz);
        }
    }

    protected static float ease(float x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }
}
