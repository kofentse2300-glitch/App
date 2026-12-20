package com.jujutsukaisen.registry;

import com.jujutsukaisen.JujutsuKaisenMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, JujutsuKaisenMod.MOD_ID);

    public static final RegistryObject<SoundEvent> CURSED_PULSE = register("cursed_pulse");
    public static final RegistryObject<SoundEvent> BLACK_FLASH = register("black_flash");
    public static final RegistryObject<SoundEvent> DOMAIN_CHIME = register("domain_chime");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () ->
                SoundEvent.createVariableRangeEvent(new ResourceLocation(JujutsuKaisenMod.MOD_ID, name)));
    }

    private ModSounds() {}
}
