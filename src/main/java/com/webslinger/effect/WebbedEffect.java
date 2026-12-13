package com.webslinger.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Stuck in webbing: heavily slowed and unable to jump (jump is cancelled in ServerEvents). */
public class WebbedEffect extends MobEffect {
    public WebbedEffect() {
        super(MobEffectCategory.HARMFUL, 0xE6E6EE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "5b2f0c1e-7a1b-4c64-9f1e-3d2c9a8b7e10",
                -0.85D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}
