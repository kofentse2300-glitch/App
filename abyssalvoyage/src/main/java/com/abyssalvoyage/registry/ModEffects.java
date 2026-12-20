package com.abyssalvoyage.registry;

import com.abyssalvoyage.AbyssalVoyageMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, AbyssalVoyageMod.MODID);

    public static final RegistryObject<MobEffect> SEDATED = MOB_EFFECTS.register("sedated", SedatedEffect::new);

    private ModEffects() {}

    public static final class SedatedEffect extends MobEffect {
        public SedatedEffect() {
            super(MobEffectCategory.HARMFUL, 0x38BDF8);
            addAttributeModifier(Attributes.MOVEMENT_SPEED, "91c4e914-75a2-4a8e-b3d1-f521a0f78d3a",
                    -0.75, AttributeModifier.Operation.MULTIPLY_TOTAL);
            addAttributeModifier(Attributes.ATTACK_DAMAGE, "d13a18b9-9c22-41cb-8fe2-5112c82a91cf",
                    -0.80, AttributeModifier.Operation.MULTIPLY_TOTAL);
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (amplifier >= 1) {
                // True immobilization: freeze horizontal speed & vertical lunging, clear AI target & path
                Vec3 vel = entity.getDeltaMovement();
                entity.setDeltaMovement(0.0, Math.min(0.0, vel.y * 0.25), 0.0);
                entity.hurtMarked = true;
                entity.setJumping(false);
                if (entity instanceof Mob mob) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
                if (entity.level() instanceof ServerLevel sl && entity.tickCount % 6 == 0) {
                    sl.sendParticles(ParticleTypes.GLOW,
                            entity.getX(), entity.getY() + entity.getBbHeight() + 0.3, entity.getZ(),
                            2, 0.35, 0.15, 0.35, 0.02);
                    sl.sendParticles(ParticleTypes.BUBBLE_POP,
                            entity.getX(), entity.getY() + entity.getBbHeight() * 0.8, entity.getZ(),
                            2, 0.45, 0.25, 0.45, 0.01);
                }
            } else {
                // Amplifier 0: heavy drowsiness
                entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.55, 0.85, 0.55));
            }
        }
    }
}
