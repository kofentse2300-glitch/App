package com.ninjagomod.entity;

import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.registry.ModParticles;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ElementalProjectileEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<String> ELEMENT_ID =
            SynchedEntityData.defineId(ElementalProjectileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DARK_MODE =
            SynchedEntityData.defineId(ElementalProjectileEntity.class, EntityDataSerializers.BOOLEAN);

    private float damage = 10.0F;
    private int life = 60;

    public ElementalProjectileEntity(EntityType<? extends ElementalProjectileEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public void configure(LivingEntity owner, NinjagoElement element, boolean dark, float damage, Vec3 velocity) {
        this.setOwner(owner);
        this.entityData.set(ELEMENT_ID, element.getId());
        this.entityData.set(DARK_MODE, dark);
        this.damage = damage;
        this.setPos(owner.getX(), owner.getEyeY() - 0.15D, owner.getZ());
        this.setDeltaMovement(velocity);
    }

    public NinjagoElement getElement() {
        return NinjagoElement.byId(this.entityData.get(ELEMENT_ID));
    }

    public boolean isDarkMode() {
        return this.entityData.get(DARK_MODE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(ELEMENT_ID, NinjagoElement.FIRE.getId());
        this.entityData.define(DARK_MODE, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            SimpleParticleType pt = isDarkMode() ? ModParticles.DARKNESS_RIFT.get() : switch (getElement()) {
                case FIRE -> ModParticles.FIRE_SPIN.get();
                case LIGHTNING -> ModParticles.LIGHTNING_ARC.get();
                case EARTH -> ModParticles.EARTH_SHARD.get();
                case ICE -> ModParticles.ICE_CRYSTAL.get();
                default -> ModParticles.GOLDEN_ENERGY.get();
            };
            level().addParticle(pt, getX(), getY(), getZ(), 0, 0.02, 0);
            return;
        }
        if (--life <= 0) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity hit = result.getEntity();
        Entity owner = getOwner();
        if (hit == owner) return;

        if (hit instanceof LivingEntity target) {
            LivingEntity attacker = owner instanceof LivingEntity le ? le : null;
            target.hurt(attacker != null ? level().damageSources().mobAttack(attacker) : level().damageSources().magic(), damage);
            detonateEffect(target.position());
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            detonateEffect(result.getLocation());
            discard();
        }
    }

    private void detonateEffect(Vec3 pos) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        SpinjitzuTornadoEntity.spawnElementBurst(serverLevel, pos, getElement(), isDarkMode(), 18);
        serverLevel.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.55F, 1.35F);

        AABB aoe = new AABB(pos.x - 2.6, pos.y - 2.0, pos.z - 2.6, pos.x + 2.6, pos.y + 2.0, pos.z + 2.6);
        List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(LivingEntity.class, aoe);
        Entity owner = getOwner();
        for (LivingEntity le : nearby) {
            if (le == owner) continue;
            if (le instanceof LegoNpcEntity npc && npc.getRole() != LegoNpcEntity.NpcRole.TRAINING_DUMMY) continue;
            le.hurt(owner instanceof LivingEntity atk ? serverLevel.damageSources().mobAttack(atk) : serverLevel.damageSources().magic(), damage * 0.55F);
            if (isDarkMode()) {
                le.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
            } else if (getElement() == NinjagoElement.FIRE) {
                le.setSecondsOnFire(4);
            } else if (getElement() == NinjagoElement.ICE) {
                le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
            } else if (getElement() == NinjagoElement.EARTH) {
                le.push(0.0, 0.45, 0.0);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Element", getElement().getId());
        tag.putBoolean("DarkMode", isDarkMode());
        tag.putFloat("Damage", damage);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(ELEMENT_ID, tag.getString("Element"));
        this.entityData.set(DARK_MODE, tag.getBoolean("DarkMode"));
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
    }
}
