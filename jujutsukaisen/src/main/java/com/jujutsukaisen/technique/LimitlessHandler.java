package com.jujutsukaisen.technique;

import com.jujutsukaisen.capability.AbilitySlot;
import com.jujutsukaisen.capability.PlayerJujutsuData;
import com.jujutsukaisen.entity.vfx.JujutsuVfxSpawner;
import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import com.jujutsukaisen.network.packet.PlayAnimationS2CPacket;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import com.jujutsukaisen.registry.ModSounds;
import com.jujutsukaisen.util.ScheduledTaskQueue;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Complete Limitless [Gojo Satoru] technique kit:
 * R = Lapse: Blue (pulling gravitational singularity)
 * Z = Reversal: Red (compressed repulsive shockwave blast)
 * G = Spatial Warp (instant line-of-sight teleport with spatial crack)
 * X = Hollow Purple (converging Blue + Red spheres merging into a carving imaginary mass beam)
 */
public final class LimitlessHandler {

    public static void execute(ServerPlayer player, PlayerJujutsuData data, AbilitySlot slot) {
        TechniqueSpec.AbilityDef def = TechniqueSpec.lookup(data.getCursedTechnique(), slot);
        if (def == null) {
            return;
        }
        if (data.isOnCooldown(slot)) {
            return;
        }
        if (!data.consumeCursedEnergy(def.ceCost())) {
            player.displayClientMessage(Component.literal("Insufficient Cursed Energy").withStyle(ChatFormatting.AQUA), true);
            return;
        }
        data.setCooldown(slot, def.cooldownTicks());
        player.displayClientMessage(Component.literal(def.displayName()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);

        switch (slot) {
            case ABILITY_R -> castBlue(player, def);
            case ABILITY_Z -> castRed(player, def);
            case ABILITY_G -> castWarp(player, def);
            case ABILITY_X -> castHollowPurple(player, def);
            default -> {}
        }
    }

    private static void castBlue(ServerPlayer player, TechniqueSpec.AbilityDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        BlockHitResult clip = level.clip(new ClipContext(eye, eye.add(look.scale(10.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 center = clip.getType() == HitResult.Type.BLOCK ? eye.lerp(clip.getLocation(), 0.85) : eye.add(look.scale(9.0));

        broadcastAnim(player, "ability_cast", 2);
        JujutsuVfxSpawner.spawnEnergySphere(level, center, 0xFF1EB8FF, 1.55F, 38);
        JujutsuVfxSpawner.spawnVortex(level, center.add(0, -1.6, 0), 0xFF33E8FF, 1.6F, 38);
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.42F, 8));
        level.playSound(null, player.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 0.9F, 1.28F);

        for (int tick = 2; tick <= 34; tick += 4) {
            final boolean isImplosion = (tick == 34);
            ScheduledTaskQueue.schedule(tick, () -> {
                if (!player.isAlive() || level != player.serverLevel()) {
                    return;
                }
                double pullRadius = 8.5;
                AABB box = new AABB(center, center).inflate(pullRadius);
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e));
                for (LivingEntity target : targets) {
                    Vec3 tp = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                    double[] vel = AbilityPhysics.computePullVelocity(tp.x, tp.y, tp.z, center.x, center.y, center.z, 0.92);
                    target.setDeltaMovement(vel[0], vel[1], vel[2]);
                    target.hurtMarked = true;
                    target.hurt(player.damageSources().indirectMagic(player, player),
                            isImplosion ? def.baseDamage() * 2.2F : def.baseDamage());
                }
                ModNetwork.sendToNearby(level, center.x, center.y, center.z, 56.0,
                        new VfxBurstS2CPacket(
                                isImplosion ? VfxBurstS2CPacket.BurstType.SHOCKWAVE_RING : VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                                center.x, center.y, center.z,
                                center.x + (level.random.nextDouble() - 0.5) * 6.0,
                                center.y + (level.random.nextDouble() - 0.5) * 4.0,
                                center.z + (level.random.nextDouble() - 0.5) * 6.0,
                                isImplosion ? 3.8F : 1.25F,
                                isImplosion ? 14 : 7,
                                0xFF28D8FF, 0xFFFFFFFF
                        ));
                if (isImplosion) {
                    JujutsuVfxSpawner.spawnShockwaveRing(level, center, 0xFF28D8FF, 2.2F);
                }
            });
        }
    }

    private static void castRed(ServerPlayer player, TechniqueSpec.AbilityDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 muzzle = eye.add(look.scale(1.9));
        Vec3 beamEnd = eye.add(look.scale(def.range()));

        broadcastAnim(player, "ability_cast", 2);
        JujutsuVfxSpawner.spawnEnergySphere(level, muzzle, 0xFFFF1F3D, 1.35F, 20);
        JujutsuVfxSpawner.spawnShockwaveRing(level, muzzle, 0xFFFF3652, 2.0F);
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(1.15F, 11));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(11.0F, 9));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.impactFrame(2, 0xFFFF243D));
        level.playSound(null, player.blockPosition(), ModSounds.BLACK_FLASH.get(), SoundSource.PLAYERS, 1.15F, 1.22F);

        // Recoil push backward
        player.setDeltaMovement(player.getDeltaMovement().subtract(look.scale(0.45)));
        player.hurtMarked = true;

        // Luminous crimson lightning corridor
        ModNetwork.sendToNearby(level, muzzle.x, muzzle.y, muzzle.z, 64.0,
                new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                        muzzle.x, muzzle.y, muzzle.z, beamEnd.x, beamEnd.y, beamEnd.z,
                        2.1F, 14, 0xFFFF1F3D, 0xFFFFFFFF));

        AABB box = new AABB(muzzle, beamEnd).inflate(3.8);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e));
        for (LivingEntity target : targets) {
            Vec3 tc = target.getBoundingBox().getCenter();
            double d = AbilityPhysics.distanceToSegment(tc.x, tc.y, tc.z, muzzle.x, muzzle.y, muzzle.z, beamEnd.x, beamEnd.y, beamEnd.z);
            if (d <= 3.6) {
                target.hurt(player.damageSources().indirectMagic(player, player), def.baseDamage());
                double[] vel = AbilityPhysics.computeRepelVelocity(tc.x, tc.y, tc.z, muzzle.x, muzzle.y, muzzle.z, 22.0, 2.35, 0.55);
                target.setDeltaMovement(vel[0], vel[1], vel[2]);
                target.hurtMarked = true;
            }
        }
    }

    private static void castWarp(ServerPlayer player, TechniqueSpec.AbilityDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 origin = player.position();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = eye.add(look.scale(def.range()));

        BlockHitResult hit = level.clip(new ClipContext(eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 dest = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().subtract(look.scale(1.1))
                : maxEnd;
        dest = findSafeStandPos(level, dest);

        broadcastAnim(player, "dash_evade", 2);
        JujutsuVfxSpawner.spawnSpatialCrack(level, origin.add(0, 1.0, 0), player.getYRot(), 0.0F, 0xFF3CE0FF, 1.35F);

        player.teleportTo(level, dest.x, dest.y, dest.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;

        JujutsuVfxSpawner.spawnSpatialCrack(level, dest.add(0, 1.0, 0), player.getYRot(), 0.0F, 0xFF7B4BFF, 1.35F);
        ModNetwork.sendToNearby(level, dest.x, dest.y + 1.0, dest.z, 56.0,
                new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                        origin.x, origin.y + 1.0, origin.z,
                        dest.x, dest.y + 1.0, dest.z,
                        1.4F, 10, 0xFF3CE0FF, 0xFFFFFFFF));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(13.0F, 8));
        level.playSound(null, player.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 0.85F, 1.55F);
    }

    private static void castHollowPurple(ServerPlayer player, TechniqueSpec.AbilityDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-4) right = new Vec3(1, 0, 0);
        else right = right.normalize();

        broadcastAnim(player, "handsign_limitless", 4);
        Vec3 bluePos = eye.add(look.scale(2.8)).subtract(right.scale(2.2));
        Vec3 redPos = eye.add(look.scale(2.8)).add(right.scale(2.2));
        Vec3 mergePos = eye.add(look.scale(3.4));

        // Phase A: spawn converging Blue & Red spheres
        JujutsuVfxSpawner.spawnEnergySphere(level, bluePos, 0xFF1EC8FF, 1.15F, 22);
        JujutsuVfxSpawner.spawnEnergySphere(level, redPos, 0xFFFF1F3D, 1.15F, 22);
        ModNetwork.sendToNearby(level, mergePos.x, mergePos.y, mergePos.z, 72.0,
                new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                        bluePos.x, bluePos.y, bluePos.z, redPos.x, redPos.y, redPos.z,
                        1.8F, 16, 0xFFA23BFF, 0xFFFFFFFF));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(-10.0F, 18));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.65F, 18));
        level.playSound(null, player.blockPosition(), ModSounds.DOMAIN_CHIME.get(), SoundSource.PLAYERS, 1.1F, 1.18F);

        // Phase B: Merge into Hollow Purple and launch forward carving void beam!
        ScheduledTaskQueue.schedule(18, () -> {
            if (!player.isAlive() || level != player.serverLevel()) {
                return;
            }
            Vec3 fireLook = player.getLookAngle().normalize();
            Vec3 start = player.getEyePosition().add(fireLook.scale(2.6));
            boolean grief = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);

            JujutsuVfxSpawner.spawnEnergySphere(level, start, 0xFFA23BFF, 2.75F, 34);
            JujutsuVfxSpawner.spawnSpatialCrack(level, start, player.getYRot(), player.getXRot(), 0xFFB85CFF, 2.8F);
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.hitStop(3));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.impactFrame(4, 0xFFA23BFF));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(17.0F, 16));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(1.65F, 18));
            level.playSound(null, player.blockPosition(), ModSounds.BLACK_FLASH.get(), SoundSource.PLAYERS, 1.5F, 0.72F);

            for (int step = 0; step < 8; step++) {
                final int idx = step;
                ScheduledTaskQueue.schedule(step * 2, () -> {
                    if (level != player.serverLevel()) {
                        return;
                    }
                    Vec3 p = start.add(fireLook.scale(idx * 3.5));
                    JujutsuVfxSpawner.spawnEnergySphere(level, p, 0xFF9C2FFF, 2.1F, 14);
                    JujutsuVfxSpawner.spawnShockwaveRing(level, p, 0xFFC56CFF, 2.6F);
                    ModNetwork.sendToNearby(level, p.x, p.y, p.z, 84.0,
                            new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.BLACK_FLASH_CRACK,
                                    p.x, p.y, p.z, fireLook.x, fireLook.y, fireLook.z,
                                    2.5F, 12, 0xFFB042FF, 0xFF0A0212));

                    // Carve soft/non-unbreakable blocks along imaginary mass void path
                    if (grief) {
                        BlockPos centerBp = BlockPos.containing(p);
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                for (int dz = -1; dz <= 1; dz++) {
                                    BlockPos bp = centerBp.offset(dx, dy, dz);
                                    BlockState state = level.getBlockState(bp);
                                    if (!state.isAir() && state.getDestroySpeed(level, bp) >= 0.0F
                                            && state.getDestroySpeed(level, bp) < 40.0F) {
                                        level.removeBlock(bp, false);
                                    }
                                }
                            }
                        }
                    }

                    AABB hitBox = new AABB(p, p).inflate(4.2);
                    List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class, hitBox,
                            e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e));
                    for (LivingEntity foe : foes) {
                        foe.hurt(player.damageSources().indirectMagic(player, player), def.baseDamage());
                        foe.setDeltaMovement(fireLook.scale(2.1).add(0.0, 0.55, 0.0));
                        foe.hurtMarked = true;
                    }
                });
            }
        });
    }

    private static Vec3 findSafeStandPos(ServerLevel level, Vec3 desired) {
        BlockPos bp = BlockPos.containing(desired);
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos test = bp.above(dy);
            if (level.getBlockState(test).isAir() && level.getBlockState(test.above()).isAir()) {
                return new Vec3(desired.x, test.getY(), desired.z);
            }
        }
        return desired;
    }

    private static void broadcastAnim(ServerPlayer player, String animName, int fadeTicks) {
        PlayAnimationS2CPacket pkt = new PlayAnimationS2CPacket(player.getId(), animName, fadeTicks, true);
        ModNetwork.sendToPlayer(player, pkt);
        ModNetwork.sendToTracking(player, pkt);
    }

    private LimitlessHandler() {}
}
