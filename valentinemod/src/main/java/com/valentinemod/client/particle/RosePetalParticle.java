package com.valentinemod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class RosePetalParticle extends TextureSheetParticle {
    private final float rotSpeed;

    protected RosePetalParticle(ClientLevel level, double x, double y, double z,
                                double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.quadSize = 0.10f + random.nextFloat() * 0.06f;
        this.lifetime = 60 + random.nextInt(35);
        this.gravity = 0.04f;
        this.xd = vx + (random.nextDouble() - 0.5) * 0.03;
        this.yd = vy;
        this.zd = vz + (random.nextDouble() - 0.5) * 0.03;
        this.rotSpeed = (random.nextFloat() - 0.5f) * 0.12f;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.rotSpeed;
        this.xd += Math.sin(this.age * 0.12) * 0.002;
        if (this.onGround) {
            this.remove();
        }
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
            return new RosePetalParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
