package dev.saint.combat;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** Bleeding: a slow, nasty damage over time that leaves red drops. */
public class Bleed extends MobEffect {
    public Bleed() {
        super(MobEffectCategory.HARMFUL, 0x8A0303);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amp) {
        return duration % 16 == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity e, int amp) {
        e.invulnerableTime = 0;
        e.hurt(e.damageSources().generic(), 1.0f + amp);
        if (e.level() instanceof ServerLevel l) {
            l.sendParticles(new DustParticleOptions(new Vector3f(0.65f, 0.02f, 0.04f), 1.3f), e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 7, 0.25, 0.3, 0.25, 0.02);
        }
    }
}
