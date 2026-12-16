package com.manhuntmod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class DebrisChipParticle extends TextureSheetParticle {
    protected DebrisChipParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.lifetime = 16 + level.random.nextInt(10);
        this.quadSize = 0.11F + level.random.nextFloat() * 0.07F;
        this.gravity = 0.9F;
        float shade = 0.55F + level.random.nextFloat() * 0.35F;
        this.rCol = shade;
        this.gCol = shade;
        this.bCol = shade;
        this.pickSprite(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) { this.sprites = sprites; }
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new DebrisChipParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
