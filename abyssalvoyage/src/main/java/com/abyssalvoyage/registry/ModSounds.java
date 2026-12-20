package com.abyssalvoyage.registry;

import com.abyssalvoyage.AbyssalVoyageMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, AbyssalVoyageMod.MODID);

    public static final RegistryObject<SoundEvent> WRENCH_PACK = register("wrench_pack");
    public static final RegistryObject<SoundEvent> TRANQ_SHOT = register("tranq_shot");
    public static final RegistryObject<SoundEvent> HARPOON_FIRE = register("harpoon_fire");
    public static final RegistryObject<SoundEvent> TSUNAMI_HORN = register("tsunami_horn");

    private ModSounds() {}

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(AbyssalVoyageMod.MODID, name)));
    }
}
