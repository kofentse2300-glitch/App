package com.webslinger.registry;

import com.webslinger.WebSlingerMod;
import com.webslinger.effect.WebbedEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    private ModEffects() {}

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, WebSlingerMod.MODID);

    public static final RegistryObject<MobEffect> WEBBED = EFFECTS.register("webbed", WebbedEffect::new);
}
