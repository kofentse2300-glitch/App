package com.manhuntmod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ManhuntMod.MODID);

    public static final RegistryObject<SoundEvent> MACHINE_GUN_FIRE = reg("machine_gun_fire");
    public static final RegistryObject<SoundEvent> GUN_MAG_OUT = reg("gun_mag_out");
    public static final RegistryObject<SoundEvent> GUN_MAG_IN = reg("gun_mag_in");
    public static final RegistryObject<SoundEvent> GUN_BOLT_RACK = reg("gun_bolt_rack");
    public static final RegistryObject<SoundEvent> BULLET_IMPACT_STONE = reg("bullet_impact_stone");
    public static final RegistryObject<SoundEvent> BULLET_EXPLOSION = reg("bullet_explosion");
    public static final RegistryObject<SoundEvent> ROOF_COLLAPSE = reg("roof_collapse");
    public static final RegistryObject<SoundEvent> SHIELD_BLOCK = reg("shield_block");
    public static final RegistryObject<SoundEvent> SHIELD_BREAK = reg("shield_break");
    public static final RegistryObject<SoundEvent> SHIELD_RECHARGE = reg("shield_recharge");
    public static final RegistryObject<SoundEvent> SHIELD_SHOCKWAVE = reg("shield_shockwave");
    public static final RegistryObject<SoundEvent> MANHUNT_START = reg("manhunt_start");
    public static final RegistryObject<SoundEvent> MANHUNT_PAUSE = reg("manhunt_pause");
    public static final RegistryObject<SoundEvent> MANHUNT_END = reg("manhunt_end");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ManhuntMod.MODID, name)));
    }
}
