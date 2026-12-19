package com.valentinemod.effect;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;

public class CharmedEffect extends MobEffect {
    public CharmedEffect() {
        super(MobEffectCategory.NEUTRAL, ValentineConstants.COLOR_CHARM_AURA);
        addAttributeModifier(Attributes.MOVEMENT_SPEED,
                "9f6b4b9c-4f2d-4c91-a210-4b28a21c8101",
                -0.25, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(ModParticles.FLOATING_HEART.get(),
                    entity.getX(), entity.getY() + entity.getBbHeight() + 0.25, entity.getZ(),
                    1, 0.3, 0.15, 0.3, 0.02);
            if (entity instanceof Animal animal && animal.canFallInLove()) {
                animal.setInLoveTime(200);
            }
            if (entity instanceof Mob mob && mob.getTarget() != null && entity.tickCount % 20 == 0) {
                mob.setTarget(null);
            }
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }
}
