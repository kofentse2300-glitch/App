package com.inkwellforge.entity.projectile;

import com.inkwellforge.core.WeaponType;
import com.inkwellforge.entity.boss.AbstractCupBossEntity;
import com.inkwellforge.registry.InkwellEntities;
import com.inkwellforge.world.ArenaManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

public class InkShotProjectile extends Projectile {
    private static final EntityDataAccessor<Integer> DATA_WEAPON =
            SynchedEntityData.defineId(InkShotProjectile.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_EX =
            SynchedEntityData.defineId(InkShotProjectile.class, EntityDataSerializers.BOOLEAN);

    private float damage = 4.5f;
    private int ageTicks = 0;
    private int bouncesLeft = 0;

    public InkShotProjectile(EntityType<? extends InkShotProjectile> type, Level level) {
        super(type, level);
    }

    public InkShotProjectile(Level level, LivingEntity owner, WeaponType weapon, boolean isEx, float damage) {
        this(InkwellEntities.INK_SHOT.get(), level);
        this.setOwner(owner);
        this.setWeaponType(weapon);
        this.setEx(isEx);
        this.damage = damage;
        this.bouncesLeft = weapon == WeaponType.LOBBER ? (isEx ? 3 : 2) : 0;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_WEAPON, 0);
        this.entityData.define(DATA_EX, false);
    }

    public WeaponType getWeaponType() {
        WeaponType[] vals = WeaponType.values();
        int idx = Math.max(0, Math.min(vals.length - 1, this.entityData.get(DATA_WEAPON)));
        return vals[idx];
    }

    public void setWeaponType(WeaponType type) {
        this.entityData.set(DATA_WEAPON, type.ordinal());
    }

    public boolean isEx() {
        return this.entityData.get(DATA_EX);
    }

    public void setEx(boolean ex) {
        this.entityData.set(DATA_EX, ex);
    }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        if (ageTicks > (isEx() ? 85 : 55)) {
            this.discard();
            return;
        }

        Vec3 vel = this.getDeltaMovement();
        WeaponType wt = getWeaponType();

        // Homing behavior for Chaser orbs
        if (wt == WeaponType.CHASER && !this.level().isClientSide()) {
            final Vec3 currentVel = vel;
            List<LivingEntity> candidates = this.level().getEntitiesOfClass(
                    LivingEntity.class,
                    this.getBoundingBox().inflate(18.0),
                    e -> e != this.getOwner() && e.isAlive() && (e instanceof AbstractCupBossEntity || !(e instanceof net.minecraft.world.entity.player.Player)));
            candidates.stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(this)))
                    .ifPresent(target -> {
                        Vec3 toTarget = target.getEyePosition().add(0, -0.5, 0).subtract(this.position()).normalize();
                        Vec3 blended = currentVel.normalize().lerp(toTarget, isEx() ? 0.34 : 0.24).normalize().scale(wt.getProjectileSpeed());
                        this.setDeltaMovement(blended);
                    });
            vel = this.getDeltaMovement();
        }

        // Lobber arc gravity
        if (wt == WeaponType.LOBBER) {
            vel = vel.add(0, -0.055, 0);
            this.setDeltaMovement(vel);
        }

        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            this.onHit(hit);
        }

        Vec3 next = this.position().add(this.getDeltaMovement());
        this.setPos(next.x, next.y, next.z);

        // If inside arena rail, keep Z nicely aligned
        if (this.level().isClientSide()) {
            int hex = wt.getColorHex();
            float r = ((hex >> 16) & 0xFF) / 255.0f;
            float g = ((hex >> 8) & 0xFF) / 255.0f;
            float b = (hex & 0xFF) / 255.0f;
            this.level().addParticle(new DustParticleOptions(new Vector3f(r, g, b), isEx() ? 1.6f : 0.9f),
                    this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!super.canHitEntity(target)) return false;
        Entity owner = this.getOwner();
        return owner == null || !target.is(owner);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (this.level().isClientSide()) return;
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target instanceof LivingEntity living && living != owner) {
            living.invulnerableTime = 0;
            living.hurt(this.damageSources().thrown(this, owner), damage);
            if (owner instanceof ServerPlayer sp) {
                ArenaManager.addHitCharge(sp, damage);
                if (this.level() instanceof ServerLevel sl) {
                    int hex = getWeaponType().getColorHex();
                    float r = ((hex >> 16) & 0xFF) / 255.0f;
                    float g = ((hex >> 8) & 0xFF) / 255.0f;
                    float b = (hex & 0xFF) / 255.0f;
                    sl.sendParticles(new DustParticleOptions(new Vector3f(r, g, b), isEx() ? 1.9f : 1.1f),
                            target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                            isEx() ? 14 : 6, 0.35, 0.35, 0.35, 0.08);
                }
            }
            if (isEx()) {
                this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                        SoundSource.PLAYERS, 0.55f, 1.35f);
            }
            if (!isEx() || target instanceof AbstractCupBossEntity) {
                this.discard();
            }
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        if (hit.getType() == HitResult.Type.BLOCK && getWeaponType() == WeaponType.LOBBER && bouncesLeft > 0) {
            bouncesLeft--;
            Vec3 v = this.getDeltaMovement();
            this.setDeltaMovement(v.x * 0.85, Math.abs(v.y) * 0.72 + 0.16, v.z * 0.85);
            this.level().playSound(null, this.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.5f, 1.2f);
            return;
        }
        super.onHit(hit);
        if (!this.level().isClientSide() && hit.getType() == HitResult.Type.BLOCK) {
            this.discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.damage = tag.getFloat("Dmg");
        this.setWeaponType(WeaponType.byId(tag.getString("Weapon")));
        this.setEx(tag.getBoolean("IsEx"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Dmg", this.damage);
        tag.putString("Weapon", getWeaponType().getId());
        tag.putBoolean("IsEx", isEx());
    }
}
