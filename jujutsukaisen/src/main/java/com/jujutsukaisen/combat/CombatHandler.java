package com.jujutsukaisen.combat;

import com.jujutsukaisen.capability.CursedTechnique;
import com.jujutsukaisen.capability.PlayerJujutsuData;
import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import com.jujutsukaisen.network.packet.PlayAnimationS2CPacket;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import com.jujutsukaisen.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Server-authoritative melee combo execution, hit-cone detection, upward launch / slam physics,
 * and Black Flash spatial distortion crits.
 */
public final class CombatHandler {

    public static void executeComboHit(ServerPlayer player, PlayerJujutsuData data, byte moveForward, byte moveStrafe) {
        ServerLevel level = player.serverLevel();
        CursedTechnique tech = data.getCursedTechnique();

        int remainingBefore = data.getComboWindowTicks();
        int stepIndex = data.advanceCombo(level.getGameTime(), PlayerJujutsuData.DEFAULT_COMBO_WINDOW_TICKS);
        ComboTiming.StepSpec spec = ComboTiming.getStep(stepIndex);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        // Broadcast synced PlayerAnimator combo swing to caster + nearby trackers
        PlayAnimationS2CPacket animPkt = new PlayAnimationS2CPacket(
                player.getId(), spec.animationName(), spec.fadeTicks(), true);
        ModNetwork.sendToPlayer(player, animPkt);
        ModNetwork.sendToTracking(player, animPkt);

        // Subtle forward combat lunge so combos feel snappy and anime-kinetic
        Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
        if (flatLook.lengthSqr() > 1.0E-4) {
            flatLook = flatLook.normalize();
            double lunge = spec.isFinisher() ? 0.55 : 0.24;
            player.setDeltaMovement(player.getDeltaMovement().add(flatLook.scale(lunge)));
            player.hurtMarked = true;
        }

        // Curved smear ribbon VFX ahead of player
        Vec3 arcPos = eye.add(look.scale(1.65)).add(0.0, -0.22, 0.0);
        int primary = spec.isFinisher() ? 0xFFFF1A2F : tech.getPrimaryColor();
        int core = spec.isFinisher() ? 0xFF0A0206 : 0xFFFFFFFF;
        ModNetwork.sendToNearby(level, arcPos.x, arcPos.y, arcPos.z, 48.0,
                new VfxBurstS2CPacket(
                        VfxBurstS2CPacket.BurstType.SLASH_RIBBON,
                        arcPos.x, arcPos.y, arcPos.z,
                        look.x, look.y, look.z,
                        spec.arcScale(), spec.arcTicks(), primary, core
                ));

        // Cone hit detection across nearby living entities
        AABB searchBox = player.getBoundingBox().inflate(spec.reach() + 1.0);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox,
                e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e));

        boolean anyHit = false;
        boolean triggeredBlackFlash = false;
        boolean ceReinforced = data.isCeReinforcementActive();

        Vec3 impactCenter = arcPos;
        for (LivingEntity target : candidates) {
            Vec3 targetCenter = target.getBoundingBox().getCenter();
            Vec3 rel = targetCenter.subtract(eye);
            if (!BlackFlashMath.isInHitCone(look.x, look.y, look.z, rel.x, rel.y, rel.z,
                    spec.reach(), BlackFlashMath.DEFAULT_MIN_HIT_DOT)) {
                continue;
            }
            anyHit = true;
            impactCenter = targetCenter;

            boolean isBlackFlash = !triggeredBlackFlash && BlackFlashMath.shouldTriggerBlackFlash(
                    ceReinforced,
                    spec.isFinisher(),
                    remainingBefore,
                    data.getBlackFlashCooldownTicks(),
                    player.getRandom().nextDouble()
            );

            float damage = BlackFlashMath.computeHitDamage(spec.baseDamage(), ceReinforced, isBlackFlash);
            target.hurt(player.damageSources().playerAttack(player), damage);

            // Directional knockback + uppercut launch / heavy slam downward drive
            Vec3 kbDir = new Vec3(rel.x, 0.0, rel.z);
            if (kbDir.lengthSqr() < 1.0E-4) {
                kbDir = flatLook;
            } else {
                kbDir = kbDir.normalize();
            }
            double kbMult = isBlackFlash ? 1.85 : 1.0;
            Vec3 newMotion = kbDir.scale(spec.knockbackHorizontal() * kbMult)
                    .add(0.0, spec.knockbackVertical() * (isBlackFlash ? 1.2 : 1.0), 0.0);
            target.setDeltaMovement(newMotion);
            target.hurtMarked = true;

            if (isBlackFlash) {
                triggeredBlackFlash = true;
                data.setBlackFlashCooldownTicks(BlackFlashMath.BLACK_FLASH_COOLDOWN_TICKS);
                data.setCursedEnergy(data.getCursedEnergy() + BlackFlashMath.BLACK_FLASH_CE_RESTORE);
            }
        }

        if (triggeredBlackFlash) {
            ModNetwork.sendToNearby(level, impactCenter.x, impactCenter.y, impactCenter.z, 64.0,
                    new VfxBurstS2CPacket(
                            VfxBurstS2CPacket.BurstType.BLACK_FLASH_CRACK,
                            impactCenter.x, impactCenter.y, impactCenter.z,
                            look.x, look.y, look.z,
                            2.8F, 16, 0xFFFF1428, 0xFF060104
                    ));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.hitStop(3));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.impactFrame(4, 0xFFFF182F));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(12.0F, 9));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(1.4F, 11));
            level.playSound(null, player.blockPosition(), ModSounds.BLACK_FLASH.get(), SoundSource.PLAYERS, 1.3F, 0.96F);
            player.displayClientMessage(Component.literal("BLACK FLASH").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
        } else if (spec.isFinisher() && anyHit) {
            ModNetwork.sendToNearby(level, impactCenter.x, impactCenter.y, impactCenter.z, 52.0,
                    new VfxBurstS2CPacket(
                            VfxBurstS2CPacket.BurstType.SHOCKWAVE_RING,
                            impactCenter.x, impactCenter.y - 0.5, impactCenter.z,
                            0.0, 1.0, 0.0,
                            3.0F, 14, primary, 0xFFFFFFFF
                    ));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.hitStop(2));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.95F, 8));
            level.playSound(null, player.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 1.0F, 0.78F);
        } else if (anyHit) {
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.38F, 4));
            level.playSound(null, player.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 0.65F, 1.15F + stepIndex * 0.06F);
        } else {
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.18F, 3));
        }
    }

    private CombatHandler() {}
}
