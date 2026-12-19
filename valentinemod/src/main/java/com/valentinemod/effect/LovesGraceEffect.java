package com.valentinemod.effect;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class LovesGraceEffect extends MobEffect {
    public LovesGraceEffect() {
        super(MobEffectCategory.BENEFICIAL, ValentineConstants.COLOR_GRACE_AURA);
        addAttributeModifier(Attributes.MOVEMENT_SPEED,
                "9f6b4b9c-4f2d-4c91-a210-4b28a21c8202",
                0.15, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.getHealth() < entity.getMaxHealth()) {
            entity.heal(1.0f + amplifier * 0.5f);
        }
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(ModParticles.GOLDEN_SPARKLE.get(),
                    entity.getX(), entity.getY() + entity.getBbHeight() * 0.65, entity.getZ(),
                    1, 0.35, 0.3, 0.35, 0.01);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 30 == 0;
    }
}
