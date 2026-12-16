package com.manhuntmod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class BulletSparkParticle extends TextureSheetParticle {
    protected BulletSparkParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.lifetime = 8 + level.random.nextInt(7);
        this.quadSize = 0.09F + level.random.nextFloat() * 0.06F;
        this.gravity = 0.45F;
        this.rCol = 1.0F;
        this.gCol = 0.78F;
        this.bCol = 0.28F;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.alpha = Math.max(0F, 1.0F - (this.age / (float) this.lifetime));
    }

    @Override
    public int getLightColor(float pt) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) { this.sprites = sprites; }
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new BulletSparkParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
