package com.miraculousmod.entity;

import com.miraculousmod.core.VfxType;
import com.miraculousmod.network.ModNetwork;
import com.miraculousmod.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class AkumaEntity extends Projectile {
    private int ageTicks = 0;
    private float phaseOffset = 0f;

    public AkumaEntity(EntityType<? extends AkumaEntity> type, Level level) {
        super(type, level);
    }

    public AkumaEntity(Level level, LivingEntity owner, Vec3 pos, Vec3 dir, float phaseOffset) {
        this(ModEntities.AKUMA.get(), level);
        setOwner(owner);
        setPos(pos.x, pos.y, pos.z);
        setDeltaMovement(dir.normalize().scale(0.85));
        this.phaseOffset = phaseOffset;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (ageTicks > 85) {
            discard();
            return;
        }
        Entity owner = getOwner();
        Vec3 vel = getDeltaMovement();
        if (!level().isClientSide && ageTicks > 4) {
            List<LivingEntity> targets = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14.0),
                e -> e.isAlive() && e != owner && (e instanceof Enemy || e.getLastHurtByMob() == owner));
            targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
            if (!targets.isEmpty()) {
                Vec3 desired = targets.get(0).position().add(0, targets.get(0).getBbHeight() * 0.6, 0).subtract(position()).normalize().scale(0.95);
                vel = vel.scale(0.82).add(desired.scale(0.24));
            }
            // Graceful butterfly weave
            double flutter = Math.sin(ageTicks * 0.45 + phaseOffset) * 0.04;
            vel = vel.add(0, flutter, 0);
            setDeltaMovement(vel);
        }

        if (!level().isClientSide) {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this,
                e -> e instanceof LivingEntity le && le.isAlive() && e != owner);
            if (hit.getType() == HitResult.Type.ENTITY) {
                onHitEntity((EntityHitResult) hit);
                return;
            } else if (hit.getType() == HitResult.Type.BLOCK) {
                onHitBlock((BlockHitResult) hit);
                return;
            }
        }

        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        if (!level().isClientSide && level() instanceof ServerLevel sl && ageTicks % 5 == 0) {
            ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, position(), Vec3.ZERO, 0.8f, 0xC96BFF, 0x2B1040, 12);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (result.getEntity() instanceof LivingEntity target) {
            Entity owner = getOwner();
            target.hurt(owner instanceof LivingEntity lo ? damageSources().mobProjectile(this, lo) : damageSources().magic(), 6.5f);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            level().playSound(null, target.blockPosition(), SoundEvents.ALLAY_HURT, SoundSource.PLAYERS, 0.8f, 0.75f);
            if (level() instanceof ServerLevel sl) {
                ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, target.position().add(0, 1, 0), Vec3.ZERO, 2.2f, 0xC96BFF, 0x5A2E85, 22);
                ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, target.position().add(0, 1, 0), Vec3.ZERO, 1.8f, 0xE5A0FF, 0x4B286D, 14);
            }
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        discard();
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { ageTicks = tag.getInt("Age"); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { tag.putInt("Age", ageTicks); }
}
