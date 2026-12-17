package com.miraculousmod.system;

import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.core.VfxType;
import com.miraculousmod.network.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side companion for Miraculous traversal.
 * IMPORTANT: Never overwrite ServerPlayer horizontal velocity with setDeltaMovement + hurtMarked
 * during continuous movement (Minecraft player horizontal motion is client-authoritative, so
 * pushing server velocity every tick zeroes out WASD and causes severe rubber-banding!).
 * All continuous movement physics (Spider-Man sky-swing, wall-run, hover, glide, shield-surf,
 * Wind/Water Dragon form, air-jump impulse) run smoothly on the client in ClientMovement.java;
 * this class supplies passive attributes/effects, anti-fly reset, flip-animation broadcasts,
 * sounds, and trail VFX.
 */
public final class MovementSystem {

    public static void tickTransformedMovement(ServerPlayer sp, PlayerMiraculousState st, MiraculousType type) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        sp.fallDistance = 0f;

        if (sp.onGround()) {
            st.setAirJumpsUsed(0);
            st.setHoverTicksRemaining(Math.min(120, st.getHoverTicksRemaining() + 6));
        } else {
            // Keep server anti-fly from kicking heroes during multi-jumps, swings, hovers, and Wind Dragon flight
            MiraculousManager.resetAboveGroundTicks(sp);
        }

        // Refresh crisp passive hero buffs without spamming packets (every 10 ticks)
        if (sp.tickCount % 10 == 0) {
            int jumpAmp = switch (type) {
                case CAT, FOX -> 2;
                case LADYBUG, DRAGON, BEE, PEACOCK -> 1;
                case TURTLE, BUTTERFLY -> 1;
            };
            sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 35, jumpAmp, true, false, false));
            if (type == MiraculousType.CAT) {
                // Canon: Cat Noir has feline night vision!
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false, false));
            }
            if (type == MiraculousType.DRAGON && st.getWaterFormTicks() > 0) {
                sp.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 30, 2, true, false, false));
            }
        }

        // Ambient traversal VFX trails (never modifying velocity!)
        if (type == MiraculousType.TURTLE && st.getShieldSurfTicks() > 0 && sp.tickCount % 3 == 0) {
            ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.position().add(0, 0.14, 0),
                new Vec3(sp.getYRot(), 90, 0), 1.45f, 0x4CFFA0, 0x228048, 6);
        }
        if (st.getGrappleTicks() > 0) {
            MiraculousManager.resetAboveGroundTicks(sp);
        }
    }

    /** Called when client executes a midair 360-degree flip jump. */
    public static boolean notifyAirJump(ServerPlayer sp) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type == null || st.isInCutscene()) return false;
        if (st.getAirJumpsUsed() >= type.getMaxAirJumps() + 1) return false;
        st.setAirJumpsUsed(st.getAirJumpsUsed() + 1);
        sp.fallDistance = 0f;
        MiraculousManager.resetAboveGroundTicks(sp);

        if (sp.level() instanceof ServerLevel sl) {
            ModNetwork.broadcastAnim(sp, type.getFlipAnim(), true, 1);
            int c1 = type == MiraculousType.DRAGON ? st.getDragonStance().getPrimaryColor() : type.getGlowColor();
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.15, 0),
                Vec3.ZERO, 2.2f, c1, 0xFFFFFF, 11);
            if (type == MiraculousType.PEACOCK) {
                ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, sp.position().add(0, 0.4, 0), Vec3.ZERO, 1.8f, 0x1CCAD8, 0xFF4FD8, 12);
            } else if (type == MiraculousType.BUTTERFLY) {
                ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, sp.position().add(0, 0.4, 0), Vec3.ZERO, 1.8f, 0xC96BFF, 0x2B1040, 12);
            } else if (type == MiraculousType.LADYBUG) {
                ModNetwork.broadcastVfx(sl, VfxType.SWARM_LADYBUG, sp.position().add(0, 0.4, 0), Vec3.ZERO, 1.6f, 0xFF2E63, 0xFFD166, 12);
            }
            float pitch = 1.25f + st.getAirJumpsUsed() * 0.18f;
            sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.32f, Math.min(2.0f, pitch));
            sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45f, Math.min(2.0f, pitch + 0.25f));
        }
        return true;
    }

    /** Called when client executes a wall-kick backflip (Cat Noir / Ladybug). */
    public static void notifyWallKick(ServerPlayer sp) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type == null || st.isInCutscene()) return;
        st.setAirJumpsUsed(Math.max(0, st.getAirJumpsUsed() - 1));
        sp.fallDistance = 0f;
        MiraculousManager.resetAboveGroundTicks(sp);
        if (sp.level() instanceof ServerLevel sl) {
            ModNetwork.broadcastAnim(sp, type.getFlipAnim(), true, 1);
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.8, 0),
                new Vec3(sp.getYRot(), 0, 90), 2.0f, type.getGlowColor(), 0xFFFFFF, 10);
            sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, 1.65f);
        }
    }

    /** Called when Ladybug or Queen Bee initiates a hold-R sky-swing / tether-zip. */
    public static void notifySwingStart(ServerPlayer sp) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type != MiraculousType.LADYBUG && type != MiraculousType.BEE) return;
        if (!st.getCooldowns().isReady(0)) return;
        st.setActiveWeaponAnimTicks(26);
        st.setGrappleAnchor(sp.getEyePosition().add(sp.getLookAngle().scale(14)).add(0, 12, 0), 80);
        st.setAirJumpsUsed(0);
        st.getCombo().weaveSkill(false);
        sp.fallDistance = 0f;
        MiraculousManager.resetAboveGroundTicks(sp);
        if (sp.level() instanceof ServerLevel sl) {
            ModNetwork.broadcastAnim(sp, type.getAbilityAnim('r'), true, 1);
            sl.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.95f,
                type == MiraculousType.BEE ? 1.85f : 1.45f);
            sl.playSound(null, sp.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.45f, 1.75f);
        }
    }

    /** Called when Ladybug or Queen Bee releases a swing into a flipping vault launch. */
    public static void notifySwingRelease(ServerPlayer sp) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type != MiraculousType.LADYBUG && type != MiraculousType.BEE) return;
        st.clearGrapple();
        st.setAirJumpsUsed(0);
        st.getCooldowns().start(0, type.getCooldownRTicks());
        sp.fallDistance = 0f;
        MiraculousManager.resetAboveGroundTicks(sp);
        if (sp.level() instanceof ServerLevel sl) {
            ModNetwork.broadcastAnim(sp, type.getFlipAnim(), true, 1);
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.6, 0),
                Vec3.ZERO, 2.4f, type.getGlowColor(), 0xFFFFFF, 10);
            sl.playSound(null, sp.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.85f, 1.6f);
        }
        ModNetwork.syncState(sp, st);
    }

    /** Lightweight heartbeat while hovering/gliding/swinging so the server never anti-fly kicks. */
    public static void keepAloft(ServerPlayer sp) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        if (st.getActiveType() == null) return;
        sp.fallDistance = 0f;
        MiraculousManager.resetAboveGroundTicks(sp);
    }
}
