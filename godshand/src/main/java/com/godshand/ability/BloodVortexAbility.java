package com.godshand.ability;

import com.godshand.network.BloodVortexPacket;
import com.godshand.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class BloodVortexAbility {
    public static final int CAPTURE_RADIUS = 24;
    public static final int MAX_TARGETS = 48;
    public static final int DETONATION_TICK = 63;

    private BloodVortexAbility() {}

    public static void cast(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 center = player.position().add(look.x * 9.0, 5.5, look.z * 9.0);
        AABB box = new AABB(
                center.x - CAPTURE_RADIUS, center.y - CAPTURE_RADIUS * 0.75, center.z - CAPTURE_RADIUS,
                center.x + CAPTURE_RADIUS, center.y + CAPTURE_RADIUS * 0.75, center.z + CAPTURE_RADIUS
        );

        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box, e ->
                e.isAlive() && e.getId() != player.getId() && !(e instanceof Player p && p.getAbilities().instabuild)
        );
        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));
        if (candidates.size() > MAX_TARGETS) {
            candidates = new ArrayList<>(candidates.subList(0, MAX_TARGETS));
        }

        int[] entityIds = new int[candidates.size()];
        List<UUID> uuids = new ArrayList<>(candidates.size());
        double[] baseAngles = new double[candidates.size()];
        double[] baseRadii = new double[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            LivingEntity e = candidates.get(i);
            entityIds[i] = e.getId();
            uuids.add(e.getUUID());
            baseAngles[i] = (Math.PI * 2.0 * i) / Math.max(1, candidates.size());
            baseRadii[i] = 3.2 + (i % 5) * 1.15;
            e.setNoGravity(true);
            e.setDeltaMovement(0, 0.25, 0);
            e.hurtMarked = true;
        }

        long seed = level.random.nextLong();
        UUID casterUuid = player.getUUID();
        int casterId = player.getId();

        // Deep ritual activation SFX
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT,
                SoundSource.PLAYERS, 2.0f, 0.65f);
        level.playSound(null, BlockPos.containing(center), SoundEvents.ELDER_GUARDIAN_CURSE,
                SoundSource.MASTER, 1.3f, 0.52f);

        ModNetwork.sendNear(level, center.x, center.y, center.z, 128.0,
                new BloodVortexPacket(casterId, center.x, center.y, center.z, entityIds, false, seed));

        TaskScheduler.schedule(new TaskScheduler.ServerTask() {
            int ticks = 0;

            @Override
            public boolean tick() {
                ticks++;
                double t = ticks / (double) DETONATION_TICK;

                if (ticks == 22 || ticks == 40 || ticks == 54) {
                    level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_HEARTBEAT,
                            SoundSource.MASTER, 2.2f, 0.7f + (float) t * 0.6f);
                }

                // Levitate, spiral, and coalesce into the central apex clot sphere
                for (int i = 0; i < uuids.size(); i++) {
                    var entity = level.getEntity(uuids.get(i));
                    if (!(entity instanceof LivingEntity le) || !le.isAlive()) continue;

                    double liftProgress = Math.min(1.0, ticks / 34.0);
                    double mergeProgress = Math.max(0.0, (ticks - 34.0) / 26.0);
                    double easedMerge = mergeProgress * mergeProgress;

                    double spin = baseAngles[i] + ticks * (0.08 + easedMerge * 0.22);
                    double radius = baseRadii[i] * (1.0 - easedMerge * 0.88);
                    double targetY = center.y - 1.5 + liftProgress * 4.2 + Math.sin(ticks * 0.14 + i) * 0.55;
                    Vec3 goal = new Vec3(
                            center.x + Math.cos(spin) * radius,
                            targetY,
                            center.z + Math.sin(spin) * radius
                    );

                    Vec3 vel = goal.subtract(le.position()).scale(0.32);
                    le.setDeltaMovement(vel);
                    le.fallDistance = 0;
                    le.hurtMarked = true;
                }

                if (ticks >= DETONATION_TICK) {
                    ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterUuid);
                    detonate(level, caster, casterId, center, uuids, entityIds, seed);
                    return true;
                }
                return false;
            }
        });
    }

    private static void detonate(ServerLevel level, ServerPlayer caster, int casterId,
                                 Vec3 center, List<UUID> uuids, int[] entityIds, long seed) {
        ModNetwork.sendNear(level, center.x, center.y, center.z, 160.0,
                new BloodVortexPacket(casterId, center.x, center.y, center.z, entityIds, true, seed));

        BlockPos bp = BlockPos.containing(center);
        level.playSound(null, bp, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.MASTER, 3.8f, 0.52f);
        level.playSound(null, bp, SoundEvents.GENERIC_EXPLODE, SoundSource.MASTER, 3.6f, 0.6f);
        level.playSound(null, bp, SoundEvents.GLASS_BREAK, SoundSource.MASTER, 2.4f, 0.55f);
        level.playSound(null, bp, SoundEvents.WEATHER_RAIN, SoundSource.WEATHER, 1.8f, 0.72f);

        // Detonate captured entities
        for (UUID id : uuids) {
            var entity = level.getEntity(id);
            if (!(entity instanceof LivingEntity le)) continue;
            le.setNoGravity(false);
            if (!le.isAlive()) continue;

            if (caster != null) {
                le.hurt(level.damageSources().indirectMagic(caster, caster), 42.0f);
            } else {
                le.hurt(level.damageSources().magic(), 42.0f);
            }
            if (le.isAlive()) {
                Vec3 dir = le.position().subtract(center);
                if (dir.lengthSqr() < 0.001) dir = new Vec3(level.random.nextGaussian(), 0.5, level.random.nextGaussian());
                dir = dir.normalize();
                le.push(dir.x * 1.9, 0.9 + dir.y * 0.6, dir.z * 1.9);
                le.hurtMarked = true;
            }
        }

        // Splash damage to anything else in blast radius
        double radius = 16.0;
        AABB splashBox = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
        for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, splashBox)) {
            if (le.getId() == casterId || uuids.contains(le.getUUID())) continue;
            if (le instanceof Player p && p.getAbilities().instabuild) continue;
            double dist = le.position().distanceTo(center);
            if (dist > radius) continue;
            double falloff = 1.0 - dist / radius;
            float dmg = (float) (8.0 + 18.0 * falloff);
            if (caster != null) {
                le.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            } else {
                le.hurt(level.damageSources().magic(), dmg);
            }
            Vec3 dir = le.position().subtract(center).normalize();
            le.push(dir.x * 1.4 * falloff, 0.55 * falloff, dir.z * 1.4 * falloff);
            le.hurtMarked = true;
        }
    }
}
