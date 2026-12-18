package com.shangrilafrontier.core;

import com.shangrilafrontier.ShangriLaFrontierMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SLFEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
        DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ShangriLaFrontierMod.MOD_ID);

    public static final RegistryObject<MobEffect> LYCAGON_MARK = EFFECTS.register("lycagon_mark",
        () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x1A2E44)
            .addAttributeModifier(Attributes.ATTACK_SPEED, "5b3d0001-1a2b-4c3d-9e0f-000000000001", 0.12, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> MUD_SLOW = EFFECTS.register("mud_slow",
        () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x5A523B)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "5b3d0001-1a2b-4c3d-9e0f-000000000002", -0.35, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> VORPAL_OVERDRIVE = EFFECTS.register("vorpal_overdrive",
        () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0x4CE3FF)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, "5b3d0001-1a2b-4c3d-9e0f-000000000003", 0.35, AttributeModifier.Operation.MULTIPLY_TOTAL)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "5b3d0001-1a2b-4c3d-9e0f-000000000004", 0.20, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> CLEAR_SKY_SHOCK = EFFECTS.register("clear_sky_shock",
        () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x7EC8FF)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "5b3d0001-1a2b-4c3d-9e0f-000000000005", -0.18, AttributeModifier.Operation.MULTIPLY_TOTAL));

    private static final class SimpleEffect extends MobEffect {
        SimpleEffect(MobEffectCategory cat, int color) {
            super(cat, color);
        }
    }

    private SLFEffects() {}
}
