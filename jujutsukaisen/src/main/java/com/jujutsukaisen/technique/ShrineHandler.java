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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Complete Shrine [Ryomen Sukuna] technique kit:
 * R = Dismantle (3 rapid flying 3D slash arcs slicing down a corridor)
 * Z = Cleave (target-locked 5-slash barrage scaling with target missing health)
 * G = Spiderweb Step (high-speed directional slashing dash with crimson afterimage)
 * X = Fuga (Open) (swirling flame vortex charge into colossal solar-crimson blast)
 */
public final class ShrineHandler {

    public static void execute(ServerPlayer player, PlayerJujutsuData data, AbilitySlot slot,
                               byte moveForward, byte moveStrafe) {
        TechniqueSpec.AbilityDef def = TechniqueSpec.lookup(data.getCursedTechnique(), slot);
        if (def == null) {
            return;
        }
        if (data.isOnCooldown(slot)) {
            return;
        }
        if (!data.consumeCursedEnergy(def.ceCost())) {
            player.displayClientMessage(Component.literal("Insufficient Cursed Energy").withStyle(ChatFormatting.RED), true);
            return;
        }
        data.setCooldown(slot, def.cooldownTicks());
        player.displayClientMessage(Component.literal(def.displayName()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);

        switch (slot) {
            case ABILITY_R -> castDismantle(player, def);
            case ABILITY_Z -> castCleave(player, def);
            case ABILITY_G -> castSpiderwebStep(player, def, moveForward, moveStrafe);
            case ABILITY_X -> castFuga(player, def);
            default -> {}
        }
    }

    private static void castDismantle(ServerPlayer player, TechniqueSpec.AbilityDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.getEyePosition().add(look.scale(1.6));
        float yaw = player.getYRot();
        float pitch = player.getXRot();

        broadcastAnim(player, "ability_cast", 2);
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.55F, 8));

        for (int i = 0; i < 3; i++) {
            final int wave = i;
            ScheduledTaskQueue.schedule(i * 4, () -> {
                if (!player.isAlive() || level != player.serverLevel()) {
                    return;
                }
                Vec3 end = start.add(look.scale(def.range()));
                Vec3 mid = start.add(look.scale(3.5 + wave * 5.0));
                float tiltPitch = pitch + (wave - 1) * 18.0F;

                JujutsuVfxSpawner.spawnSlashArc(level, mid, yaw, tiltPitch, wave == 1 ? 0xFFFFFFFF : 0xFFFF1E34, 2.2F);
                ModNetwork.sendToNearby(level, mid.x, mid.y, mid.z, 64.0,
                        new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.SLASH_RIBBON,
                                mid.x, mid.y, mid.z, look.x, look.y, look.z,
                                2.4F, 10, 0xFFFF1A2F, 0xFF0A0206));
                level.playSound(null, player.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 0.9F, 1.35F + wave * 0.14F);

                AABB box = new AABB(start, end).inflate(2.4);
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e));
                for (LivingEntity target : targets) {
                    Vec3 tc = target.getBoundingBox().getCenter();
                    double d = AbilityPhysics.distanceToSegment(tc.x, tc.y, tc.z, start.x, start.y, start.z, end.x, end.y, end.z);
                    if (d <= 2.3) {
                        target.hurt(player.damageSources().indirectMagic(player, player), def.baseDamage());
                        target.hurtTime = 0; // Allow rapid multi-slash hits
                    }
                }
            });
        }
    }

    private static void castCleave(ServerPlayer player, TechniqueSpec.AbilityDef def) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        broadcastAnim(player, "ability_cast", 2);

        AABB search = player.getBoundingBox().inflate(def.range());
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e));
        targets.sort(Comparator.comparingDouble(e -> {
            Vec3 rel = e.getBoundingBox().getCenter().subtract(eye).normalize();
            return -rel.dot(look);
        }));

        if (targets.isEmpty()) {
            // Unleash local cleave burst ahead even if no lock target
            Vec3 fallback = eye.add(look.scale(4.5));
            JujutsuVfxSpawner.spawnSpatialCrack(level, fallback, player.getYRot(), player.getXRot(), 0xFFFF1A2F, 2.0F);
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.5F, 6));
            return;
        }

        List<LivingEntity> locked = targets.subList(0, Math.min(3, targets.size()));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.95F, 14));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(8.0F, 12));

        for (int slash = 0; slash < 5; slash++) {
            final int sIdx = slash;
            ScheduledTaskQueue.schedule(slash * 3, () -> {
                if (!player.isAlive() || level != player.serverLevel()) {
                    return;
                }
                for (LivingEntity target : locked) {
                    if (!target.isAlive()) {
                        continue;
                    }
                    Vec3 tc = target.getBoundingBox().getCenter();
                    float yaw = (sIdx * 72.0F) % 360.0F;
                    float pitch = (sIdx % 2 == 0) ? 35.0F : -35.0F;
                    JujutsuVfxSpawner.spawnSlashArc(level, tc, yaw, pitch, 0xFFFF1834, 1.9F);
                    ModNetwork.sendToNearby(level, tc.x, tc.y, tc.z, 56.0,
                            new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                                    tc.x - 1.5, tc.y + (sIdx % 2 == 0 ? 1.2 : -1.0), tc.z - 1.2,
                                    tc.x + 1.5, tc.y + (sIdx % 2 == 0 ? -1.0 : 1.2), tc.z + 1.2,
                                    1.2F, 7, 0xFFFF1A2F, 0xFF0A0206));

                    float dmg = AbilityPhysics.computeCleaveDamage(def.baseDamage(), target.getHealth(), target.getMaxHealth());
                    target.hurtTime = 0;
                    target.hurt(player.damageSources().indirectMagic(player, player), dmg);
                }
                level.playSound(null, player.blockPosition(), ModSounds.BLACK_FLASH.get(), SoundSource.PLAYERS, 0.75F, 1.35F + sIdx * 0.08F);
            });
        }
    }

    private static void castSpiderwebStep(ServerPlayer player, TechniqueSpec.AbilityDef def,
                                          byte moveForward, byte moveStrafe) {
        ServerLevel level = player.serverLevel();
        Vec3 origin = player.position();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
        if (flatLook.lengthSqr() < 1.0E-4) flatLook = Vec3.directionFromRotation(0.0F, player.getYRot());
        else flatLook = flatLook.normalize();
        Vec3 right = new Vec3(-flatLook.z, 0.0, flatLook.x);
        Vec3 dir = (moveForward == 0 && moveStrafe == 0)
                ? flatLook
                : flatLook.scale(moveForward).add(right.scale(-moveStrafe)).normalize();

        broadcastAnim(player, "dash_evade", 2);
        player.setDeltaMovement(dir.scale(1.85).add(0.0, 0.24, 0.0));
        player.hurtMarked = true;

        Vec3 end = origin.add(dir.scale(8.5));
        ModNetwork.sendToNearby(level, origin.x, origin.y + 1.0, origin.z, 56.0,
                new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                        origin.x, origin.y + 1.0, origin.z,
                        end.x, end.y + 1.0, end.z,
                        1.55F, 10, 0xFFFF1A2F, 0xFF0B0206));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(12.0F, 9));

        AABB sweep = new AABB(origin, end).inflate(2.2);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, sweep,
                e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e));
        for (LivingEntity target : targets) {
            target.hurt(player.damageSources().indirectMagic(player, player), def.baseDamage());
            JujutsuVfxSpawner.spawnSlashArc(level, target.getBoundingBox().getCenter(), player.getYRot(), 18.0F, 0xFFFF1A2F, 1.5F);
        }
    }

    private static void castFuga(ServerPlayer player, TechniqueSpec.AbilityDef def) {
        ServerLevel level = player.serverLevel();
        broadcastAnim(player, "handsign_shrine", 4);
        JujutsuVfxSpawner.spawnVortex(level, player.position(), 0xFFFF6818, 2.0F, 26);
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(-9.0F, 20));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.58F, 20));
        level.playSound(null, player.blockPosition(), ModSounds.DOMAIN_CHIME.get(), SoundSource.PLAYERS, 1.05F, 0.78F);

        ScheduledTaskQueue.schedule(22, () -> {
            if (!player.isAlive() || level != player.serverLevel()) {
                return;
            }
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 blastCenter = eye.add(look.scale(12.0));

            JujutsuVfxSpawner.spawnEnergySphere(level, blastCenter, 0xFFFF5210, 3.2F, 34);
            JujutsuVfxSpawner.spawnShockwaveRing(level, blastCenter, 0xFFFFA822, 3.6F);
            JujutsuVfxSpawner.spawnShockwaveRing(level, blastCenter.add(0, 1.4, 0), 0xFFFF2A10, 3.1F);
            JujutsuVfxSpawner.spawnSpatialCrack(level, blastCenter, player.getYRot(), 0.0F, 0xFFFF8818, 2.8F);

            ModNetwork.sendToNearby(level, blastCenter.x, blastCenter.y, blastCenter.z, 84.0,
                    new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                            eye.x, eye.y - 0.2, eye.z, blastCenter.x, blastCenter.y, blastCenter.z,
                            2.4F, 14, 0xFFFF6618, 0xFFFFF4C2));
            ModNetwork.sendToNearby(level, blastCenter.x, blastCenter.y, blastCenter.z, 84.0,
                    new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.BLACK_FLASH_CRACK,
                            blastCenter.x, blastCenter.y, blastCenter.z, look.x, look.y, look.z,
                            3.1F, 16, 0xFFFF4A10, 0xFF1A0500));

            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.hitStop(3));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.impactFrame(4, 0xFFFF6618));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(15.0F, 14));
            ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(1.75F, 18));
            level.playSound(null, player.blockPosition(), ModSounds.BLACK_FLASH.get(), SoundSource.PLAYERS, 1.5F, 0.62F);

            AABB area = new AABB(blastCenter, blastCenter).inflate(9.5);
            List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e));
            for (LivingEntity foe : foes) {
                Vec3 tc = foe.getBoundingBox().getCenter();
                foe.hurt(player.damageSources().onFire(), def.baseDamage());
                foe.setSecondsOnFire(7);
                double[] vel = AbilityPhysics.computeRepelVelocity(tc.x, tc.y, tc.z, blastCenter.x, blastCenter.y, blastCenter.z, 10.5, 2.2, 0.85);
                foe.setDeltaMovement(vel[0], vel[1], vel[2]);
                foe.hurtMarked = true;
            }
        });
    }

    private static void broadcastAnim(ServerPlayer player, String animName, int fadeTicks) {
        PlayAnimationS2CPacket pkt = new PlayAnimationS2CPacket(player.getId(), animName, fadeTicks, true);
        ModNetwork.sendToPlayer(player, pkt);
        ModNetwork.sendToTracking(player, pkt);
    }

    private ShrineHandler() {}
}
