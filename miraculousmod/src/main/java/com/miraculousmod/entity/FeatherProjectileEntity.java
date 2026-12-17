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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class FeatherProjectileEntity extends Projectile {
    private int ageTicks = 0;
    private double curveRate = 0.0;

    public FeatherProjectileEntity(EntityType<? extends FeatherProjectileEntity> type, Level level) {
        super(type, level);
    }

    public FeatherProjectileEntity(Level level, LivingEntity owner, Vec3 pos, Vec3 dir, double curveRate) {
        this(ModEntities.FEATHER_PROJECTILE.get(), level);
        setOwner(owner);
        setPos(pos.x, pos.y, pos.z);
        setDeltaMovement(dir.normalize().scale(1.35));
        this.curveRate = curveRate;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (ageTicks > 48) {
            discard();
            return;
        }
        Vec3 vel = getDeltaMovement();
        if (Math.abs(curveRate) > 1e-4) {
            double c = Math.cos(curveRate);
            double s = Math.sin(curveRate);
            vel = new Vec3(vel.x * c - vel.z * s, vel.y, vel.x * s + vel.z * c);
            setDeltaMovement(vel);
        }
        Entity owner = getOwner();
        if (!level().isClientSide) {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this,
                e -> e instanceof LivingEntity le && le.isAlive() && e != owner && !(e instanceof SentimonsterEntity));
            if (hit.getType() == HitResult.Type.ENTITY) {
                onHitEntity((EntityHitResult) hit);
                return;
            } else if (hit.getType() == HitResult.Type.BLOCK) {
                onHitBlock((BlockHitResult) hit);
                return;
            }
        }
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (result.getEntity() instanceof LivingEntity target) {
            Entity owner = getOwner();
            target.hurt(owner instanceof LivingEntity lo ? damageSources().mobProjectile(this, lo) : damageSources().magic(), 5.5f);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
            level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 0.7f, 1.45f);
            if (level() instanceof ServerLevel sl) {
                ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, target.position().add(0, 1, 0), Vec3.ZERO, 1.5f, 0x1CCAD8, 0xFF4FD8, 16);
            }
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        discard();
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { ageTicks = tag.getInt("Age"); curveRate = tag.getDouble("Curve"); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { tag.putInt("Age", ageTicks); tag.putDouble("Curve", curveRate); }
}
