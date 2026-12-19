package com.valentinemod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class GoldenSparkleParticle extends TextureSheetParticle {
    protected GoldenSparkleParticle(ClientLevel level, double x, double y, double z,
                                    double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.quadSize = 0.09f + random.nextFloat() * 0.06f;
        this.lifetime = 20 + random.nextInt(14);
        this.gravity = 0.0f;
        this.hasPhysics = false;
        this.xd = vx;
        this.yd = vy + 0.01;
        this.zd = vz;
        this.pickSprite(sprites);
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public void tick() {
        super.tick();
        float t = (float) this.age / (float) this.lifetime;
        this.alpha = Math.max(0.0f, 1.0f - t);
        this.quadSize *= 0.96f;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) { this.sprites = sprites; }
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double vx, double vy, double vz) {
            return new GoldenSparkleParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
