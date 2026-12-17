package com.toonphysics.client.particle;

import com.toonphysics.core.CartoonMath;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class ToonSpriteParticle extends TextureSheetParticle {
    public enum Style {
        STAR, POW, DUST, INK, SWEAT, RING
    }

    private final SpriteSet sprites;
    private final Style style;
    private final float baseSize;
    private final float spinSpeed;

    protected ToonSpriteParticle(ClientLevel level, double x, double y, double z,
                                 double vx, double vy, double vz, SpriteSet sprites, Style style) {
        super(level, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.style = style;
        switch (style) {
            case STAR -> {
                this.lifetime = 18 + random.nextInt(10);
                this.baseSize = 0.22F + random.nextFloat() * 0.1F;
                this.gravity = 0.08F;
                this.spinSpeed = (random.nextBoolean() ? 1 : -1) * (0.28F + random.nextFloat() * 0.22F);
                this.yd = Math.max(0.08, vy + 0.14);
            }
            case POW -> {
                this.lifetime = 9 + random.nextInt(5);
                this.baseSize = 0.55F + random.nextFloat() * 0.25F;
                this.gravity = 0.0F;
                this.spinSpeed = 0.18F;
                this.xd *= 0.2; this.yd *= 0.2; this.zd *= 0.2;
            }
            case DUST -> {
                this.lifetime = 16 + random.nextInt(12);
                this.baseSize = 0.34F + random.nextFloat() * 0.18F;
                this.gravity = -0.02F;
                this.spinSpeed = (random.nextFloat() - 0.5F) * 0.12F;
                this.yd += 0.04;
            }
            case INK -> {
                this.lifetime = 14 + random.nextInt(10);
                this.baseSize = 0.18F + random.nextFloat() * 0.08F;
                this.gravity = 0.12F;
                this.spinSpeed = 0.2F;
            }
            case SWEAT -> {
                this.lifetime = 14 + random.nextInt(6);
                this.baseSize = 0.28F;
                this.gravity = 0.18F;
                this.spinSpeed = 0.0F;
                this.yd += 0.16;
            }
            case RING -> {
                this.lifetime = 10;
                this.baseSize = 0.95F;
                this.gravity = 0.0F;
                this.spinSpeed = 0.08F;
                this.xd = 0; this.yd = 0.01; this.zd = 0;
            }
            default -> {
                this.lifetime = 14;
                this.baseSize = 0.25F;
                this.spinSpeed = 0.1F;
            }
        }
        this.quadSize = baseSize;
        this.roll = random.nextFloat() * 6.28F;
        this.oRoll = this.roll;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += spinSpeed;
        float u = (float) this.age / Math.max(1, this.lifetime);
        if (style == Style.POW) {
            this.quadSize = baseSize * (u < 0.28F ? CartoonMath.ease(u / 0.28F, CartoonMath.Easing.OVERSHOOT) : (1.0F - (u - 0.28F) / 0.72F));
        } else if (style == Style.RING) {
            this.quadSize = baseSize * (0.4F + u * 2.1F);
        } else if (style == Style.DUST) {
            this.quadSize = baseSize * (0.65F + u * 0.95F);
        } else {
            this.quadSize = baseSize * (1.0F - u * 0.45F);
        }
        this.alpha = CartoonMath.clamp(1.0F - u * u, 0.0F, 1.0F);
        this.xd *= 0.92;
        this.zd *= 0.92;
        this.setSpriteFromAge(sprites);
    }

    @Override
    protected int getLightColor(float partialTick) {
        if (style == Style.STAR || style == Style.POW || style == Style.RING) {
            return 0xF000F0;
        }
        return super.getLightColor(partialTick);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final Style style;

        public Provider(SpriteSet sprites, Style style) {
            this.sprites = sprites;
            this.style = style;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double vx, double vy, double vz) {
            return new ToonSpriteParticle(level, x, y, z, vx, vy, vz, sprites, style);
        }
    }
}
