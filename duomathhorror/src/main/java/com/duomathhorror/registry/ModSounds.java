package com.duomathhorror.registry;

import com.duomathhorror.DuoMathHorrorMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, DuoMathHorrorMod.MODID);

    public static final RegistryObject<SoundEvent> QUIZ_CHIME = register("quiz_chime");
    public static final RegistryObject<SoundEvent> STREAK_REWARD = register("streak_reward");
    public static final RegistryObject<SoundEvent> ANGRY_CRACK = register("angry_crack");
    public static final RegistryObject<SoundEvent> HUNT_SQUELCH = register("hunt_squelch");
    public static final RegistryObject<SoundEvent> JUMPSCARE_SCREECH = register("jumpscare_screech");
    public static final RegistryObject<SoundEvent> APOLOGY_BELL = register("apology_bell");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(DuoMathHorrorMod.MODID, name)));
    }
}
