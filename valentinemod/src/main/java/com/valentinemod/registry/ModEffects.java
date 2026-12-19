package com.valentinemod.registry;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.effect.CharmedEffect;
import com.valentinemod.effect.LovesGraceEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> REGISTER =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ValentineConstants.MOD_ID);

    public static final RegistryObject<MobEffect> CHARMED = REGISTER.register("charmed", CharmedEffect::new);
    public static final RegistryObject<MobEffect> LOVES_GRACE = REGISTER.register("loves_grace", LovesGraceEffect::new);

    private ModEffects() {}
}
