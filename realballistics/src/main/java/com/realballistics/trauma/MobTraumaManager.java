package com.realballistics.trauma;

import com.realballistics.ballistics.HitZone;
import com.realballistics.network.NetworkHandler;
import com.realballistics.network.SyncMobTraumaPacket;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MobTraumaManager {
    private static final UUID LIMP_SPEED_UUID = UUID.fromString("7d3f5a12-4c21-41e0-8a73-11aa22bb3301");
    private static final UUID CRAWL_SPEED_UUID = UUID.fromString("7d3f5a12-4c21-41e0-8a73-11aa22bb3302");
    private static final UUID BLEED_FREEZE_UUID = UUID.fromString("7d3f5a12-4c21-41e0-8a73-11aa22bb3303");

    private static final DustParticleOptions BLOOD_DUST = new DustParticleOptions(new Vector3f(0.68f, 0.04f, 0.04f), 1.15f);

    private static final Map<Integer, MobTraumaData> SERVER_DATA = new ConcurrentHashMap<>();
    private static final Map<Integer, MobTraumaData> CLIENT_DATA = new ConcurrentHashMap<>();

    private MobTraumaManager() {}

    public static MobTraumaData getOrCreate(LivingEntity entity) {
        Map<Integer, MobTraumaData> map = entity.level().isClientSide ? CLIENT_DATA : SERVER_DATA;
        return map.computeIfAbsent(entity.getId(), id -> new MobTraumaData());
    }

    public static MobTraumaData get(Entity entity) {
        if (entity == null) return null;
        return entity.level().isClientSide ? CLIENT_DATA.get(entity.getId()) : SERVER_DATA.get(entity.getId());
    }

    public static MobTraumaData getClient(int entityId) {
        return CLIENT_DATA.get(entityId);
    }

    public static void putClient(int entityId, MobTraumaData data) {
        CLIENT_DATA.put(entityId, data);
    }

    public static void applyLocationalHit(ServerLevel level, ServerPlayer shooter, LivingEntity target,
                                          HitZone zone, float damage, Vec3 bulletDir, float knockback) {
        MobTraumaData trauma = getOrCreate(target);
        boolean wasClutching = trauma.clutchingChest;

        // Impulse flinch
        trauma.hitRecoilPitch = -0.35f - (zone == HitZone.HEAD ? 0.45f : 0.0f);
        trauma.hitRecoilYaw = (float) ((level.random.nextDouble() - 0.5) * 0.5);
        trauma.hitRecoilTicks = 8;

        switch (zone) {
            case HEAD -> {
                trauma.headSnapBack = 1.0f;
                trauma.headSnapVel = 0.0f;
                level.playSound(null, target.getX(), target.getEyeY(), target.getZ(),
                        SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 1.0f, 0.72f);
                if (target.getHealth() - damage <= 0.0f) {
                    trauma.headshotKilled = true;
                }
            }
            case LEFT_LEG -> {
                trauma.leftLegCrippled = true;
                trauma.recomputeDerived();
                updateMovementModifiers(target, trauma);
            }
            case RIGHT_LEG -> {
                trauma.rightLegCrippled = true;
                trauma.recomputeDerived();
                updateMovementModifiers(target, trauma);
            }
            case LEFT_ARM -> DisarmHandler.handleArmShot(level, target, trauma, false, bulletDir);
            case RIGHT_ARM -> DisarmHandler.handleArmShot(level, target, trauma, true, bulletDir);
            case CHEST -> {
                // Critical/heavy chest shot puts the mob down clutching its chest & bleeding out!
                float postHp = target.getHealth() - damage;
                if (!wasClutching && (postHp <= target.getMaxHealth() * 0.58f || postHp <= 0.0f)) {
                    trauma.clutchingChest = true;
                    trauma.bleedTicksRemaining = 110; // ~5.5s bleeding out!
                    updateMovementModifiers(target, trauma);
                    if (target instanceof Mob mob) {
                        mob.getNavigation().stop();
                        mob.stopUsingItem();
                    }
                    // Keep alive briefly so player actually sees it fall clutching its chest & bleed out!
                    if (postHp <= 0.0f) {
                        damage = Math.max(0.5f, target.getHealth() - 1.5f);
                    }
                }
            }
        }

        // Blood burst particles at hit zone
        double py = target.getY() + switch (zone) {
            case HEAD -> target.getBbHeight() * 0.88;
            case CHEST -> target.getBbHeight() * 0.56;
            case LEFT_ARM, RIGHT_ARM -> target.getBbHeight() * 0.60;
            case LEFT_LEG, RIGHT_LEG -> target.getBbHeight() * 0.22;
        };
        level.sendParticles(BLOOD_DUST, target.getX(), py, target.getZ(),
                zone == HitZone.HEAD ? 18 : 10, 0.16, 0.14, 0.16, 0.04);

        // Apply damage via vanilla damage source
        DamageSource source = level.damageSources().playerAttack(shooter);
        target.invulnerableTime = 0; // allow rapid full-auto / shotgun pellets to register cleanly
        target.hurt(source, damage);
        target.push(bulletDir.x * knockback, 0.04, bulletDir.z * knockback);

        // Sync trauma immediately to tracking clients
        syncToTracking(target, trauma);
    }

    private static void updateMovementModifiers(LivingEntity target, MobTraumaData trauma) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(LIMP_SPEED_UUID);
        speed.removeModifier(CRAWL_SPEED_UUID);
        speed.removeModifier(BLEED_FREEZE_UUID);

        if (trauma.clutchingChest) {
            speed.addTransientModifier(new AttributeModifier(BLEED_FREEZE_UUID, "RB BleedFreeze", -0.98,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        } else if (trauma.crawling) {
            speed.addTransientModifier(new AttributeModifier(CRAWL_SPEED_UUID, "RB Crawl", -0.78,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        } else if (trauma.limping) {
            speed.addTransientModifier(new AttributeModifier(LIMP_SPEED_UUID, "RB Limp", -0.45,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    public static void syncToTracking(LivingEntity target, MobTraumaData trauma) {
        if (target.level().isClientSide) return;
        NetworkHandler.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY.with(() -> target),
                new SyncMobTraumaPacket(target.getId(), trauma)
        );
    }

    public static void clearAll(ServerLevel level) {
        for (Integer id : SERVER_DATA.keySet()) {
            Entity e = level.getEntity(id);
            if (e instanceof LivingEntity le) {
                AttributeInstance speed = le.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) {
                    speed.removeModifier(LIMP_SPEED_UUID);
                    speed.removeModifier(CRAWL_SPEED_UUID);
                    speed.removeModifier(BLEED_FREEZE_UUID);
                }
            }
        }
        SERVER_DATA.clear();
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        MobTraumaData trauma = get(entity);
        if (trauma == null) return;

        if (entity.level().isClientSide) {
            // Smooth client-side animation blending
            float moveSpeed = (float) Math.hypot(entity.getDeltaMovement().x, entity.getDeltaMovement().z);
            float phaseStep = trauma.crawling ? (0.14f + moveSpeed * 1.9f)
                    : (trauma.limping ? (0.11f + moveSpeed * 1.4f) : 0.08f);
            trauma.animPhase += phaseStep;
            trauma.clutchBlend += ((trauma.clutchingChest ? 1.0f : 0.0f) - trauma.clutchBlend) * 0.16f;
            trauma.crawlBlend += ((trauma.crawling ? 1.0f : 0.0f) - trauma.crawlBlend) * 0.16f;
            trauma.headBendBlend += ((trauma.headSnapBack > 0.02f || trauma.headshotKilled ? 1.0f : 0.0f) - trauma.headBendBlend) * 0.35f;
            if (!trauma.headshotKilled && trauma.headSnapBack > 0.0f) {
                trauma.headSnapBack = Math.max(0.0f, trauma.headSnapBack - 0.032f);
            }
            if (trauma.hitRecoilTicks > 0) trauma.hitRecoilTicks--;
            return;
        }

        // Server-side trauma logic
        ServerLevel level = (ServerLevel) entity.level();
        boolean dirty = false;

        if (trauma.hitRecoilTicks > 0) {
            trauma.hitRecoilTicks--;
        }
        if (!trauma.headshotKilled && trauma.headSnapBack > 0.0f) {
            trauma.headSnapBack = Math.max(0.0f, trauma.headSnapBack - 0.035f);
            if (trauma.headSnapBack == 0.0f) dirty = true;
        }

        if (trauma.clutchingChest) {
            trauma.bleedTicksRemaining--;
            if (entity instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
            // Bleed particles every 4 ticks
            if (trauma.bleedTicksRemaining % 4 == 0) {
                level.sendParticles(BLOOD_DUST,
                        entity.getX() + (level.random.nextDouble() - 0.5) * 0.35,
                        entity.getY() + 0.35,
                        entity.getZ() + (level.random.nextDouble() - 0.5) * 0.35,
                        3, 0.08, 0.06, 0.08, 0.01);
            }
            // Periodic bleed-out damage
            if (trauma.bleedTicksRemaining % 20 == 0 && entity.isAlive()) {
                entity.hurt(level.damageSources().generic(), 1.5f);
            }
            if (trauma.bleedTicksRemaining <= 0 && entity.isAlive()) {
                entity.hurt(level.damageSources().generic(), 999.0f);
            }
        } else if (trauma.crawling && entity.tickCount % 16 == 0 && entity.isAlive()) {
            // Subtle blood trail when crawling
            level.sendParticles(BLOOD_DUST, entity.getX(), entity.getY() + 0.12, entity.getZ(),
                    1, 0.08, 0.02, 0.08, 0.0);
        } else if (trauma.limping && entity instanceof Mob mob && entity.tickCount % 12 == 0) {
            // Limping hop/stumble cadence
            Vec3 dm = mob.getDeltaMovement();
            if (Math.hypot(dm.x, dm.z) > 0.02) {
                level.sendParticles(BLOOD_DUST, entity.getX(), entity.getY() + 0.25, entity.getZ(),
                        1, 0.06, 0.04, 0.06, 0.0);
            }
        }

        if (dirty) {
            syncToTracking(entity, trauma);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity livingAttacker) {
            MobTraumaData trauma = get(livingAttacker);
            if (trauma != null && DisarmHandler.cannotAttack(livingAttacker, trauma)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide) {
            MobTraumaData data = SERVER_DATA.get(entity.getId());
            if (data != null) {
                syncToTracking(entity, data);
                // Leave briefly for death animation, pruned on unload/next cleanup
                if (SERVER_DATA.size() > 512) {
                    SERVER_DATA.remove(entity.getId());
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof LivingEntity living && event.getEntity() instanceof ServerPlayer player) {
            MobTraumaData data = SERVER_DATA.get(living.getId());
            if (data != null && data.hasAnyTrauma()) {
                NetworkHandler.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> player),
                        new SyncMobTraumaPacket(living.getId(), data)
                );
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            CLIENT_DATA.clear();
        }
    }
}
