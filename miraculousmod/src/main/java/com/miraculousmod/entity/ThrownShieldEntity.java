package com.miraculousmod.entity;

import com.miraculousmod.core.VfxType;
import com.miraculousmod.network.ModNetwork;
import com.miraculousmod.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ThrownShieldEntity extends Projectile {
    private final Set<Integer> hitIds = new HashSet<>();
    private int bouncesLeft = 4;
    private boolean returning = false;
    private int ageTicks = 0;

    public ThrownShieldEntity(EntityType<? extends ThrownShieldEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    public ThrownShieldEntity(Level level, LivingEntity owner, Vec3 direction) {
        this(ModEntities.THROWN_SHIELD.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.15, owner.getZ());
        setDeltaMovement(direction.normalize().scale(1.55));
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (ageTicks > 90) {
            discard();
            return;
        }
        Entity owner = getOwner();
        if (returning) {
            this.noPhysics = true;
            if (owner == null || !owner.isAlive()) {
                discard();
                return;
            }
            Vec3 toOwner = owner.position().add(0, owner.getBbHeight() * 0.6, 0).subtract(position());
            if (toOwner.lengthSqr() < 2.2) {
                if (!level().isClientSide) {
                    level().playSound(null, owner.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7f, 1.45f);
                }
                discard();
                return;
            }
            setDeltaMovement(toOwner.normalize().scale(1.65));
        } else if (ageTicks > 22) {
            returning = true;
        }

        if (!level().isClientSide && !returning) {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitTarget);
            if (hit.getType() == HitResult.Type.ENTITY) {
                onHitEntity((EntityHitResult) hit);
            } else if (hit.getType() == HitResult.Type.BLOCK) {
                onHitBlock((BlockHitResult) hit);
            }
        }

        Vec3 vel = getDeltaMovement();
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);

        if (!level().isClientSide && level() instanceof ServerLevel sl && ageTicks % 2 == 0) {
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, position(), Vec3.ZERO, 0.9f, 0x4CFFA0, 0x228048, 8);
        }
    }

    private boolean canHitTarget(Entity e) {
        return e instanceof LivingEntity le && le.isAlive() && e != getOwner() && !hitIds.contains(e.getId()) && !(e instanceof SentimonsterEntity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(result.getEntity() instanceof LivingEntity target)) return;
        hitIds.add(target.getId());
        Entity owner = getOwner();
        float dmg = owner instanceof LivingEntity lo ? 8.5f : 7.0f;
        target.hurt(owner instanceof LivingEntity lo ? damageSources().mobProjectile(this, lo) : damageSources().magic(), dmg);
        Vec3 push = getDeltaMovement().normalize().scale(0.65).add(0, 0.22, 0);
        target.push(push.x, push.y, push.z);
        level().playSound(null, target.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.2f + (4 - bouncesLeft) * 0.12f);
        if (level() instanceof ServerLevel sl) {
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, target.position().add(0, 1, 0), new Vec3(0, 1, 0), 2.4f, 0x4CFFA0, 0xA6E26B, 14);
        }

        bouncesLeft--;
        if (bouncesLeft > 0) {
            AABB box = target.getBoundingBox().inflate(10.0);
            List<LivingEntity> next = level().getEntitiesOfClass(LivingEntity.class, box,
                e -> canHitTarget(e) && (e instanceof Enemy || e.getLastHurtByMob() == owner));
            next.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
            if (!next.isEmpty()) {
                Vec3 dir = next.get(0).position().add(0, next.get(0).getBbHeight() * 0.5, 0).subtract(position()).normalize();
                setDeltaMovement(dir.scale(1.55));
                ageTicks = Math.min(ageTicks, 10);
                return;
            }
        }
        returning = true;
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        level().playSound(null, result.getBlockPos(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8f, 1.3f);
        returning = true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        bouncesLeft = tag.getInt("Bounces");
        returning = tag.getBoolean("Returning");
        ageTicks = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Bounces", bouncesLeft);
        tag.putBoolean("Returning", returning);
        tag.putInt("Age", ageTicks);
    }
}
