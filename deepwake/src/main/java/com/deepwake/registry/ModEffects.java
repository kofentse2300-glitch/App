package com.deepwake.registry;

import com.deepwake.DeepwakeMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, DeepwakeMod.MODID);

    public static final RegistryObject<MobEffect> SEDATED = MOB_EFFECTS.register("sedated", SedatedEffect::new);

    private ModEffects() {}

    public static final class SedatedEffect extends MobEffect {
        public SedatedEffect() {
            super(MobEffectCategory.HARMFUL, 0x38BDF8);
            addAttributeModifier(Attributes.MOVEMENT_SPEED, "91c4e914-75a2-4a8e-b3d1-f521a0f78d3a",
                    -0.38, AttributeModifier.Operation.MULTIPLY_TOTAL);
            addAttributeModifier(Attributes.ATTACK_DAMAGE, "d13a18b9-9c22-41cb-8fe2-5112c82a91cf",
                    -0.30, AttributeModifier.Operation.MULTIPLY_TOTAL);
        }

        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return duration % 10 == 0;
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (amplifier >= 2) {
                entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.55, 0.7, 0.55));
            }
        }
    }
}
