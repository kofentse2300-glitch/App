package com.realballistics.ballistics;

import com.realballistics.item.GunItem;
import com.realballistics.item.GunType;
import com.realballistics.network.MuzzleFxPacket;
import com.realballistics.network.NetworkHandler;
import com.realballistics.physics.BlockDentManager;
import com.realballistics.physics.SettledDebrisEntity;
import com.realballistics.trauma.MobTraumaData;
import com.realballistics.trauma.MobTraumaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

public final class BallisticsEngine {
    private BallisticsEngine() {}

    public static void handleServerFire(ServerPlayer player, boolean ads) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof GunItem gunItem)) return;
        ServerLevel level = player.serverLevel();
        GunType type = gunItem.getGunType();
        long now = level.getGameTime();

        if (gunItem.isReloading(stack, now)) return;

        long lastShot = stack.getOrCreateTag().getLong(GunItem.TAG_LAST_SHOT);
        if (now - lastShot < type.fireIntervalTicks) return;

        int ammo = gunItem.getAmmo(stack);
        if (ammo <= 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.7f, 1.85f);
            return;
        }

        gunItem.setAmmo(stack, ammo - 1);
        stack.getOrCreateTag().putLong(GunItem.TAG_LAST_SHOT, now);

        playGunshotSound(level, player, type);

        Vec3 eyePos = player.getEyePosition();
        Vec3 baseLook = player.getLookAngle().normalize();
        Vec3 right = baseLook.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1e-5) right = new Vec3(1, 0, 0);
        else right = right.normalize();
        Vec3 up = right.cross(baseLook).normalize();

        // Approximate muzzle start for tracer visuals
        Vec3 muzzleStart = eyePos
                .add(baseLook.scale(0.65))
                .add(right.scale(ads ? 0.0 : 0.22))
                .add(up.scale(ads ? -0.05 : -0.14));

        RandomSource rand = player.getRandom();
        float spreadMult = ads ? 0.35f : 1.0f;
        float spreadRad = (float) Math.toRadians(type.spreadDegrees * spreadMult);

        for (int p = 0; p < type.pellets; p++) {
            double rx = (rand.nextDouble() - 0.5) * 2.0 * Math.tan(spreadRad);
            double ry = (rand.nextDouble() - 0.5) * 2.0 * Math.tan(spreadRad);
            Vec3 dir = baseLook.add(right.scale(rx)).add(up.scale(ry)).normalize();
            Vec3 end = eyePos.add(dir.scale(type.range));

            BlockHitResult blockHit = level.clip(new ClipContext(
                    eyePos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            double closestDist = blockHit.getType() != HitResult.Type.MISS
                    ? eyePos.distanceTo(blockHit.getLocation())
                    : type.range;
            Vec3 bestEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : end;

            LivingEntity hitLiving = null;
            SettledDebrisEntity hitDebris = null;
            Vec3 entityHitPos = null;

            AABB searchBox = new AABB(eyePos, bestEnd).inflate(1.2);
            List<Entity> candidates = level.getEntities(player, searchBox,
                    e -> e.isPickable() && !e.isSpectator() && e.isAlive());
            for (Entity candidate : candidates) {
                AABB bb = candidate.getBoundingBox().inflate(0.14);
                Optional<Vec3> clip = bb.clip(eyePos, bestEnd);
                if (clip.isPresent()) {
                    double d = eyePos.distanceTo(clip.get());
                    if (d < closestDist) {
                        if (candidate instanceof LivingEntity le) {
                            closestDist = d;
                            hitLiving = le;
                            hitDebris = null;
                            entityHitPos = clip.get();
                        } else if (candidate instanceof SettledDebrisEntity sd) {
                            closestDist = d;
                            hitDebris = sd;
                            hitLiving = null;
                            entityHitPos = clip.get();
                        }
                    }
                }
            }

            if (hitLiving != null && entityHitPos != null) {
                bestEnd = entityHitPos;
                MobTraumaData trauma = MobTraumaManager.getOrCreate(hitLiving);
                HitZone zone = HitZoneDetector.classify(hitLiving, entityHitPos, trauma);
                float dmg = type.damage * zone.damageMultiplier;

                MobTraumaManager.applyLocationalHit(level, player, hitLiving, zone, dmg, dir, type.knockback);

                // Broadcast blood/impact tracer
                MuzzleFxPacket fx = new MuzzleFxPacket(muzzleStart, bestEnd, type, true, false,
                        zone.name(), Direction.UP);
                NetworkHandler.CHANNEL.send(
                        PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), fx);
            } else if (hitDebris != null && entityHitPos != null) {
                bestEnd = entityHitPos;
                hitDebris.applyBulletDamage(type.blockDent, level);
                MuzzleFxPacket fx = new MuzzleFxPacket(muzzleStart, bestEnd, type, false, true,
                        "", Direction.UP);
                NetworkHandler.CHANNEL.send(
                        PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), fx);
            } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                BlockPos hitPos = blockHit.getBlockPos();
                Direction face = blockHit.getDirection();
                BlockState state = level.getBlockState(hitPos);
                if (!state.isAir()) {
                    BlockDentManager.applyBulletDent(level, hitPos, face, blockHit.getLocation(),
                            dir, type.blockDent);
                }
                MuzzleFxPacket fx = new MuzzleFxPacket(muzzleStart, bestEnd, type, false, true,
                        "", face);
                NetworkHandler.CHANNEL.send(
                        PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), fx);
            } else {
                MuzzleFxPacket fx = new MuzzleFxPacket(muzzleStart, bestEnd, type, false, false,
                        "", Direction.UP);
                NetworkHandler.CHANNEL.send(
                        PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), fx);
            }
        }
    }

    private static void playGunshotSound(ServerLevel level, ServerPlayer player, GunType type) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        switch (type) {
            case M4A1 -> {
                level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.35f, 1.45f);
                level.playSound(null, x, y, z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.9f, 0.55f);
            }
            case M9A3 -> {
                level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.95f, 1.85f);
                level.playSound(null, x, y, z, SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.4f, 1.9f);
            }
            case M870 -> {
                level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.85f, 1.55f);
                level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.2f, 0.72f);
            }
        }
    }
}
