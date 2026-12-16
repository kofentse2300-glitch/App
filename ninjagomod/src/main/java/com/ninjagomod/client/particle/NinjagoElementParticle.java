package com.ninjagomod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class NinjagoElementParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float spinRate;

    protected NinjagoElementParticle(ClientLevel level, double x, double y, double z,
                                     double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.lifetime = 14 + this.random.nextInt(10);
        this.quadSize = 0.22F + this.random.nextFloat() * 0.16F;
        this.gravity = -0.02F;
        this.spinRate = (this.random.nextBoolean() ? 1 : -1) * 0.22F;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.spinRate;
        this.alpha = Math.max(0.05F, 1.0F - (this.age / (float) this.lifetime));
        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0; // Fullbright emissive VFX look
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new NinjagoElementParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
