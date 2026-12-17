package com.grandlinefruits.registry;

import com.grandlinefruits.GrandLineFruitsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.Map;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, GrandLineFruitsMod.MOD_ID);

    private static final Map<String, RegistryObject<SoundEvent>> BY_NAME = new HashMap<>();

    public static final RegistryObject<SoundEvent> RUBBER_STRETCH = reg("rubber_stretch");
    public static final RegistryObject<SoundEvent> RUBBER_SNAP = reg("rubber_snap");
    public static final RegistryObject<SoundEvent> HAKI_CLASH = reg("haki_clash");
    public static final RegistryObject<SoundEvent> GEAR2_STEAM = reg("gear2_steam");
    public static final RegistryObject<SoundEvent> GEAR3_INFLATE = reg("gear3_inflate");
    public static final RegistryObject<SoundEvent> GEAR4_BOUNCE = reg("gear4_bounce");
    public static final RegistryObject<SoundEvent> GEAR5_DRUMS = reg("gear5_drums");
    public static final RegistryObject<SoundEvent> HEAVY_IMPACT = reg("heavy_impact");
    public static final RegistryObject<SoundEvent> LIGHTNING_CRACKLE = reg("lightning_crackle");
    public static final RegistryObject<SoundEvent> FRUIT_EAT = reg("fruit_eat");

    private static RegistryObject<SoundEvent> reg(String name) {
        RegistryObject<SoundEvent> obj = SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(GrandLineFruitsMod.MOD_ID, name)));
        BY_NAME.put(name, obj);
        return obj;
    }

    public static SoundEvent byName(String name) {
        RegistryObject<SoundEvent> obj = BY_NAME.get(name);
        return obj != null ? obj.get() : RUBBER_SNAP.get();
    }

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }
}
