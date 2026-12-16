package com.apexsupercars;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ApexSupercarsMod.MODID);

    public static final RegistryObject<SoundEvent> ENGINE_LOOP = reg("engine_loop");
    public static final RegistryObject<SoundEvent> ENGINE_START = reg("engine_start");
    public static final RegistryObject<SoundEvent> GEAR_SHIFT = reg("gear_shift");
    public static final RegistryObject<SoundEvent> HORN = reg("horn");
    public static final RegistryObject<SoundEvent> TIRE_SCREECH = reg("tire_screech");
    public static final RegistryObject<SoundEvent> MOB_FLATTEN = reg("mob_flatten");
    public static final RegistryObject<SoundEvent> CRASH_THUD = reg("crash_thud");
    public static final RegistryObject<SoundEvent> REPAIR_KIT = reg("repair_kit");
    public static final RegistryObject<SoundEvent> REFUEL = reg("refuel");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation(ApexSupercarsMod.MODID, name)));
    }
}
