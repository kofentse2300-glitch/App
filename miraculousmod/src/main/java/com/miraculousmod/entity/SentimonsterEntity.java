package com.miraculousmod.entity;

import com.miraculousmod.core.VfxType;
import com.miraculousmod.network.ModNetwork;
import com.miraculousmod.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class SentimonsterEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> ATTACK_TICKS =
        SynchedEntityData.defineId(SentimonsterEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid;
    private int lifeTicks = 700; // 35s
    private int attackCooldown = 0;

    public SentimonsterEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public static SentimonsterEntity spawn(ServerLevel level, Player owner, Vec3 pos) {
        SentimonsterEntity s = new SentimonsterEntity(ModEntities.SENTIMONSTER.get(), level);
        s.ownerUuid = owner.getUUID();
        s.moveTo(pos.x, pos.y + 0.5, pos.z, owner.getYRot(), 0);
        level.addFreshEntity(s);
        ModNetwork.broadcastVfx(level, VfxType.SWARM_FEATHER, pos.add(0, 1.5, 0), Vec3.ZERO, 3.8f, 0x1CCAD8, 0xFF4FD8, 28);
        ModNetwork.broadcastVfx(level, VfxType.SHOCKWAVE_RING, pos.add(0, 0.4, 0), Vec3.ZERO, 4.2f, 0xFF4FD8, 0x1B3B8C, 22);
        return s;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 80.0)
            .add(Attributes.ATTACK_DAMAGE, 9.5)
            .add(Attributes.MOVEMENT_SPEED, 0.36)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.65);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ATTACK_TICKS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        lifeTicks--;
        if (attackCooldown > 0) attackCooldown--;
        int atk = entityData.get(ATTACK_TICKS);
        if (atk > 0) entityData.set(ATTACK_TICKS, atk - 1);

        if (lifeTicks <= 0) {
            releaseAmok();
            return;
        }

        Player owner = ownerUuid != null ? level().getPlayerByUUID(ownerUuid) : null;
        if (owner == null || !owner.isAlive()) {
            releaseAmok();
            return;
        }

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || target.distanceToSqr(owner) > 28 * 28) {
            List<LivingEntity> foes = level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(18.0),
                e -> e.isAlive() && e != owner && !(e instanceof SentimonsterEntity) && (e instanceof Enemy || e.getLastHurtByMob() == owner));
            foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(owner)));
            target = foes.isEmpty() ? null : foes.get(0);
            setTarget(target);
        }

        Vec3 desiredPos;
        if (target != null) {
            desiredPos = target.position().add(0, 0.8, 0);
            Vec3 to = desiredPos.subtract(position());
            double dist = to.length();
            if (dist > 0.1) {
                float yaw = (float) (Math.toDegrees(Math.atan2(-to.x, to.z)));
                setYRot(yaw);
                yBodyRot = yaw;
                yHeadRot = yaw;
            }
            if (dist > 2.4) {
                setDeltaMovement(getDeltaMovement().scale(0.6).add(to.normalize().scale(0.28)));
            } else {
                setDeltaMovement(getDeltaMovement().scale(0.5));
                if (attackCooldown <= 0) {
                    performSlash(target);
                }
            }
        } else {
            double ang = Math.toRadians(owner.getYRot() + 145);
            desiredPos = owner.position().add(Math.cos(ang) * 2.8, 1.3 + Math.sin(tickCount * 0.12) * 0.35, Math.sin(ang) * 2.8);
            Vec3 to = desiredPos.subtract(position());
            if (to.lengthSqr() > 0.2) {
                setDeltaMovement(to.normalize().scale(Math.min(0.45, to.length() * 0.18)));
            } else {
                setDeltaMovement(Vec3.ZERO);
            }
            setYRot(owner.getYRot());
            yBodyRot = owner.getYRot();
        }
    }

    private void performSlash(LivingEntity target) {
        attackCooldown = 22;
        entityData.set(ATTACK_TICKS, 10);
        target.hurt(damageSources().mobAttack(this), 9.5f);
        Vec3 push = target.position().subtract(position()).normalize().scale(0.55).add(0, 0.25, 0);
        target.push(push.x, push.y, push.z);
        level().playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.9f, 1.25f);
        if (level() instanceof ServerLevel sl) {
            ModNetwork.broadcastVfx(sl, VfxType.SLASH_ARC, position().add(0, 1.4, 0), new Vec3(getYRot(), 0, 22), 2.8f, 0x1CCAD8, 0xFF4FD8, 12);
        }
    }

    public void releaseAmok() {
        if (level() instanceof ServerLevel sl) {
            ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, position().add(0, 1.4, 0), Vec3.ZERO, 3.0f, 0xFF4FD8, 0x1CCAD8, 22);
            sl.playSound(null, blockPosition(), SoundEvents.ALLAY_DEATH, SoundSource.PLAYERS, 0.8f, 1.3f);
        }
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && source.getEntity().getUUID().equals(ownerUuid)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean isAlliedTo(net.minecraft.world.entity.Entity entity) {
        return entity.getUUID().equals(ownerUuid) || entity instanceof SentimonsterEntity || super.isAlliedTo(entity);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "senti_ctrl", 2, state -> {
            if (entityData.get(ATTACK_TICKS) > 0) {
                state.getController().setAnimation(ATTACK_ANIM);
            } else {
                state.getController().setAnimation(IDLE_ANIM);
            }
            return PlayState.CONTINUE;
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Life", lifeTicks);
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lifeTicks = tag.getInt("Life");
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
    }
}
