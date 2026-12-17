package com.miraculousmod.system;

import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.core.VfxType;
import com.miraculousmod.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Gives every single Miraculous its own unmistakable show-accurate traversal feel.
 */
public final class MovementSystem {
    public static void tickTransformedMovement(ServerPlayer sp, PlayerMiraculousState st, MiraculousType type) {
        ServerLevel sl = sp.serverLevel();

        if (sp.onGround()) {
            st.setAirJumpsUsed(0);
            st.setHoverTicksRemaining(st.getHoverTicksRemaining() + 3);
        }

        // Subtle superhero baseline agility (no obnoxious particles!)
        if (sp.tickCount % 20 == 0) {
            int jumpAmp = switch (type) {
                case CAT, PEACOCK -> 2;
                case LADYBUG, FOX, BEE, DRAGON -> 1;
                case TURTLE, BUTTERFLY -> 0;
            };
            sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 35, jumpAmp, true, false));
            if (type == MiraculousType.CAT) {
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false));
            } else if (type == MiraculousType.DRAGON && st.getDragonStance() == DragonStance.WATER && sp.isInWater()) {
                sp.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 35, 1, true, false));
                sp.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 35, 0, true, false));
            } else if (type == MiraculousType.DRAGON && st.getDragonStance() == DragonStance.LIGHTNING) {
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 1, true, false));
            }
        }

        Vec3 vel = sp.getDeltaMovement();

        // Carapace shield-slide when crouching while moving fast on ground
        if (type == MiraculousType.TURTLE && sp.onGround() && sp.isCrouching() && vel.horizontalDistanceSqr() > 0.04) {
            Vec3 look = sp.getLookAngle().multiply(1, 0, 1).normalize();
            sp.setDeltaMovement(vel.x * 0.72 + look.x * 0.36, vel.y, vel.z * 0.72 + look.z * 0.36);
            sp.hurtMarked = true;
            if (sp.tickCount % 4 == 0) {
                ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.15, 0), Vec3.ZERO, 1.3f, 0x4CFFA0, 0x228048, 8);
            }
        }

        // Rena Rouge afterimage shimmer ribbons while sprinting
        if (type == MiraculousType.FOX && sp.isSprinting() && sp.tickCount % 6 == 0) {
            ModNetwork.broadcastVfx(sl, VfxType.AFTERIMAGE, sp.position(), new Vec3(sp.getYRot(), 0, 0), 1.0f, 0xFFB84D, 0xE86A17, 10);
        }

        // Mayura graceful drifting feather-fall when falling
        if (type == MiraculousType.PEACOCK && !sp.onGround() && vel.y < -0.18 && !sp.isCrouching()) {
            sp.setDeltaMovement(vel.x * 1.02, Math.max(vel.y, -0.22), vel.z * 1.02);
            sp.hurtMarked = true;
            if (sp.tickCount % 6 == 0) {
                ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, sp.position().add(0, 0.4, 0), Vec3.ZERO, 1.3f, 0x1CCAD8, 0xFF4FD8, 12);
            }
        }

        // Rena Rouge crouch feather-glide
        if (type == MiraculousType.FOX && !sp.onGround() && sp.isCrouching() && vel.y < -0.16) {
            sp.setDeltaMovement(vel.x * 1.03, -0.14, vel.z * 1.03);
            sp.hurtMarked = true;
        }

        // Cat Noir feral wall-cling / slow slide on vertical walls
        if ((type == MiraculousType.CAT || type == MiraculousType.LADYBUG) && !sp.onGround() && sp.horizontalCollision && vel.y < -0.08) {
            sp.setDeltaMovement(vel.x, type == MiraculousType.CAT ? 0.08 : -0.05, vel.z);
            sp.hurtMarked = true;
        }

        // Ryuko Wind Dragon flight-cloud form
        if (type == MiraculousType.DRAGON && st.getWindFormTicks() > 0) {
            Vec3 look = sp.getLookAngle().normalize();
            sp.setDeltaMovement(look.scale(1.18));
            sp.hurtMarked = true;
            sp.fallDistance = 0f;
            if (sp.tickCount % 3 == 0) {
                ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, sp.position(), Vec3.ZERO, 1.8f, 0xD8F8FF, 0x5CE1E6, 10);
            }
        }

        // Ladybug active Yo-Yo pendulum grapple-pull
        if (type == MiraculousType.LADYBUG && st.getGrappleAnchor() != null) {
            Vec3 anchor = st.getGrappleAnchor();
            Vec3 to = anchor.subtract(sp.getEyePosition());
            double dist = to.length();
            if (dist < 2.2) {
                // Iconic rooftop crest vault on arrival!
                sp.setDeltaMovement(sp.getLookAngle().multiply(0.95, 0, 0.95).add(0, 0.72, 0));
                sp.hurtMarked = true;
                st.clearGrapple();
            } else {
                Vec3 pull = to.normalize().scale(1.15);
                // Blend subtle upward arc for sweeping cinematic swing feel
                sp.setDeltaMovement(sp.getDeltaMovement().scale(0.35).add(pull.x, pull.y + 0.14, pull.z));
                sp.hurtMarked = true;
                if (sp.tickCount % 2 == 0) {
                    ModNetwork.broadcastVfx(sl, VfxType.TETHER_LINE,
                        sp.getEyePosition().add(0, -0.25, 0), anchor, 0.14f, 0xFF2E63, 0xFFFFFF, 4);
                }
            }
        }
    }

    public static void tryAirOrWallJump(ServerPlayer sp) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type == null || st.isInCutscene() || sp.onGround()) return;
        ServerLevel sl = sp.serverLevel();

        // Check wall-kick first for Ladybug & Cat Noir
        if ((type == MiraculousType.CAT || type == MiraculousType.LADYBUG) && st.getWallKickCooldown() <= 0 && isTouchingWall(sp)) {
            Vec3 kick = sp.getLookAngle().multiply(0.75, 0, 0.75).add(0, 0.78, 0);
            sp.setDeltaMovement(kick);
            sp.hurtMarked = true;
            st.setWallKickCooldown(8);
            st.setAirJumpsUsed(Math.max(0, st.getAirJumpsUsed() - 1));
            sl.playSound(null, sp.blockPosition(), SoundEvents.GOAT_LONG_JUMP, SoundSource.PLAYERS, 0.7f, 1.35f);
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.6, 0), Vec3.ZERO, 1.8f, type.getGlowColor(), 0xFFFFFF, 10);
            return;
        }

        // Release grapple early into vault
        if (st.getGrappleAnchor() != null) {
            st.clearGrapple();
            sp.setDeltaMovement(sp.getLookAngle().multiply(1.0, 0, 1.0).add(0, 0.85, 0));
            sp.hurtMarked = true;
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position(), Vec3.ZERO, 2.0f, 0xFF2E63, 0xFFFFFF, 10);
            return;
        }

        if (st.getAirJumpsUsed() >= type.getMaxAirJumps()) return;
        st.setAirJumpsUsed(st.getAirJumpsUsed() + 1);
        Vec3 forward = sp.getLookAngle().multiply(0.52, 0, 0.52);

        if (type == MiraculousType.DRAGON && st.getDragonStance() == DragonStance.LIGHTNING) {
            // Crackling lightning hop-blink
            sp.setDeltaMovement(forward.scale(1.5).add(0, 0.72, 0));
            ModNetwork.broadcastVfx(sl, VfxType.LIGHTNING_BOLT, sp.position(), sp.position().add(forward.scale(4)).add(0, 1.2, 0), 0.2f, 0xFFE866, 0xFFFFFF, 8);
        } else {
            sp.setDeltaMovement(sp.getDeltaMovement().x * 0.4 + forward.x, type.getBonusJumpVelocity() + 0.14, sp.getDeltaMovement().z * 0.4 + forward.z);
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position(), Vec3.ZERO, 1.9f, type.getGlowColor(), type.getPrimaryColor(), 11);
        }
        sp.hurtMarked = true;
        sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.45f, 1.65f);
    }

    public static void pulseHover(ServerPlayer sp) {
        PlayerMiraculousState st = MiraculousManager.get(sp);
        MiraculousType type = st.getActiveType();
        if (type == null || st.isInCutscene() || sp.onGround()) return;
        if (type != MiraculousType.BEE && type != MiraculousType.BUTTERFLY) return;
        if (st.getHoverTicksRemaining() <= 0) return;

        st.setHoverTicksRemaining(st.getHoverTicksRemaining() - 1);
        Vec3 vel = sp.getDeltaMovement();
        double lift = type == MiraculousType.BEE ? 0.14 : 0.18;
        sp.setDeltaMovement(vel.x * 1.02, Math.min(0.42, vel.y * 0.55 + lift), vel.z * 1.02);
        sp.hurtMarked = true;
        sp.fallDistance = 0f;
        if (sp.tickCount % 5 == 0) {
            ServerLevel sl = sp.serverLevel();
            if (type == MiraculousType.BEE) {
                ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position(), Vec3.ZERO, 1.3f, 0xFFE65C, 0x18161C, 8);
            } else {
                ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, sp.position().add(0, 0.4, 0), Vec3.ZERO, 1.5f, 0xC96BFF, 0x2B1040, 12);
            }
        }
    }

    private static boolean isTouchingWall(ServerPlayer sp) {
        if (sp.horizontalCollision) return true;
        BlockPos bp = sp.blockPosition();
        for (BlockPos off : new BlockPos[]{bp.north(), bp.south(), bp.east(), bp.west()}) {
            if (!sp.level().getBlockState(off).isAir() || !sp.level().getBlockState(off.above()).isAir()) return true;
        }
        return false;
    }
}
