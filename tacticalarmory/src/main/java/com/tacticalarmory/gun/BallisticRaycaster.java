package com.tacticalarmory.gun;

import com.tacticalarmory.destruction.CollapsedStructureEntity;
import com.tacticalarmory.destruction.WorldDentManager;
import com.tacticalarmory.injury.HitZone;
import com.tacticalarmory.injury.HitZoneCalculator;
import com.tacticalarmory.injury.MobInjuryManager;
import com.tacticalarmory.injury.MobInjuryState;
import com.tacticalarmory.network.GunShotFxPacket;
import com.tacticalarmory.network.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.Optional;
import java.util.Random;

public final class BallisticRaycaster {
    private static final Random RNG = new Random();

    public static void fireWeapon(ServerPlayer shooter, GunSpec spec, boolean aiming) {
        ServerLevel level = shooter.serverLevel();
        Vec3 eye = shooter.getEyePosition();
        Vec3 look = shooter.getLookAngle();
        boolean crouching = shooter.isCrouching();
        boolean moving = shooter.getDeltaMovement().horizontalDistanceSqr() > 0.002;
        float spread = GunBallistics.computeSpread(spec, aiming, crouching, moving);

        int hitZoneOrdinal = -1;
        boolean didHitEntity = false;
        Vec3 lastEnd = eye.add(look.scale(spec.maxRange));

        for (int p = 0; p < spec.pellets; p++) {
            double[] dirArr = GunBallistics.applySpread(look.x, look.y, look.z, spread, RNG);
            Vec3 dir = new Vec3(dirArr[0], dirArr[1], dirArr[2]);
            Vec3 rawEnd = eye.add(dir.scale(spec.maxRange));
            // Subtle ballistic gravity drop
            double drop = GunBallistics.computeGravityDropAtDistance(spec, spec.maxRange);
            Vec3 end = new Vec3(rawEnd.x, rawEnd.y - drop, rawEnd.z);

            BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
            Vec3 blockHitPos = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : end;
            double maxDistSqr = eye.distanceToSqr(blockHitPos);

            AABB searchBox = shooter.getBoundingBox().expandTowards(dir.scale(spec.maxRange)).inflate(1.5);
            EntityHitResult entityHit = findClosestEntity(shooter, eye, blockHitPos, searchBox, maxDistSqr);

            if (entityHit != null) {
                Entity target = entityHit.getEntity();
                Vec3 hitPos = entityHit.getLocation();
                lastEnd = hitPos;
                double dist = eye.distanceTo(hitPos);
                float baseDmg = GunBallistics.computeDamageAtDistance(spec, dist);

                if (target instanceof LivingEntity living) {
                    MobInjuryState prev = MobInjuryManager.getState(living);
                    HitZone zone = HitZoneCalculator.classify(
                            hitPos.x, hitPos.y, hitPos.z,
                            living.getX(), living.getY(), living.getZ(),
                            living.getBbWidth(), living.getBbHeight(),
                            living.yBodyRot, prev.isCrawling()
                    );
                    float finalDmg = baseDmg * zone.damageMultiplier();
                    living.invulnerableTime = 0;
                    living.hurt(shooter.damageSources().playerAttack(shooter), finalDmg);
                    MobInjuryManager.registerHit(living, zone, hitPos);
                    didHitEntity = true;
                    hitZoneOrdinal = zone.ordinal();
                } else if (target instanceof CollapsedStructureEntity collapsed) {
                    collapsed.applyBulletDamage(baseDmg * 2.5F);
                }
            } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                lastEnd = blockHitPos;
                WorldDentManager.get(level).applyBulletImpact(
                        level, blockHit.getBlockPos(), blockHitPos, blockHit.getDirection(), dir, spec.dentPower
                );
            } else {
                lastEnd = end;
            }

            // Broadcast crisp tracer line
            ModNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> shooter),
                    new GunShotFxPacket(shooter.getId(), spec.ordinal(), eye.add(look.scale(0.6)), lastEnd, p == 0 && didHitEntity, hitZoneOrdinal)
            );
        }
    }

    private static EntityHitResult findClosestEntity(Entity shooter, Vec3 start, Vec3 end, AABB box, double maxDistSqr) {
        EntityHitResult best = null;
        double closest = maxDistSqr;
        for (Entity candidate : shooter.level().getEntities(shooter, box, e -> !e.isSpectator() && e.isPickable())) {
            AABB inflate = candidate.getBoundingBox().inflate(0.14);
            Optional<Vec3> clip = inflate.clip(start, end);
            if (inflate.contains(start)) {
                return new EntityHitResult(candidate, start);
            }
            if (clip.isPresent()) {
                double d = start.distanceToSqr(clip.get());
                if (d < closest) {
                    closest = d;
                    best = new EntityHitResult(candidate, clip.get());
                }
            }
        }
        return best;
    }

    private BallisticRaycaster() {}
}
