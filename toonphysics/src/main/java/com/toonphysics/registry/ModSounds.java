package com.toonphysics.registry;

import com.toonphysics.ToonPhysicsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ToonPhysicsMod.MOD_ID);

    public static final RegistryObject<SoundEvent> BOING = reg("boing");
    public static final RegistryObject<SoundEvent> WHEEL_SPIN = reg("wheel_spin");
    public static final RegistryObject<SoundEvent> SLIDE_WHISTLE_DOWN = reg("slide_whistle_down");
    public static final RegistryObject<SoundEvent> COYOTE_GULP = reg("coyote_gulp");
    public static final RegistryObject<SoundEvent> MALLET_POP = reg("mallet_pop");
    public static final RegistryObject<SoundEvent> MALLET_WHOOSH = reg("mallet_whoosh");
    public static final RegistryObject<SoundEvent> MALLET_BONK = reg("mallet_bonk");
    public static final RegistryObject<SoundEvent> DIZZY_STARS = reg("dizzy_stars");
    public static final RegistryObject<SoundEvent> SQUASH_INFLATE = reg("squash_inflate");
    public static final RegistryObject<SoundEvent> RUG_PULL = reg("rug_pull");
    public static final RegistryObject<SoundEvent> DOODLE_SCRIBBLE = reg("doodle_scribble");
    public static final RegistryObject<SoundEvent> DOODLE_POP = reg("doodle_pop");
    public static final RegistryObject<SoundEvent> TUNNEL_WHOOSH = reg("tunnel_whoosh");
    public static final RegistryObject<SoundEvent> ANVIL_CLANG = reg("anvil_clang");
    public static final RegistryObject<SoundEvent> BOMB_POW = reg("bomb_pow");
    public static final RegistryObject<SoundEvent> GUI_CLICK = reg("gui_click");
    // v2.0 slapstick SFX
    public static final RegistryObject<SoundEvent> WALL_SPLAT = reg("wall_splat");
    public static final RegistryObject<SoundEvent> SKID_SCREECH = reg("skid_screech");
    public static final RegistryObject<SoundEvent> PINWHEEL_WHOOSH = reg("pinwheel_whoosh");
    public static final RegistryObject<SoundEvent> AIR_STOMP = reg("air_stomp");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation(ToonPhysicsMod.MOD_ID, name)));
    }

    private ModSounds() {}
}
