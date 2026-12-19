package com.valentinemod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class FloatingHeartParticle extends TextureSheetParticle {
    private final double baseX;
    private final double baseZ;

    protected FloatingHeartParticle(ClientLevel level, double x, double y, double z,
                                    double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.baseX = x;
        this.baseZ = z;
        this.quadSize = 0.16f + random.nextFloat() * 0.08f;
        this.lifetime = 32 + random.nextInt(18);
        this.gravity = -0.02f;
        this.hasPhysics = false;
        this.xd = vx;
        this.yd = Math.max(0.02, vy);
        this.zd = vz;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float progress = (float) this.age / (float) this.lifetime;
        this.alpha = Math.max(0.0f, 1.0f - progress * progress);
        double sway = Math.sin(this.age * 0.25) * 0.04;
        this.x = baseX + sway;
        this.z = baseZ + Math.cos(this.age * 0.2) * 0.04;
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
            return new FloatingHeartParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
