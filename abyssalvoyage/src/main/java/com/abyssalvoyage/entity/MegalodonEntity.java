package com.abyssalvoyage.entity;

import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.registry.ModEffects;
import com.abyssalvoyage.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Colossal prehistoric shark that relentlessly chases players & rams ships in deep ocean waters.
 */
public class MegalodonEntity extends WaterAnimal implements GeoEntity, SedatableCreature {
    private static final EntityDataAccessor<Float> DATA_SEDATION = SynchedEntityData.defineId(MegalodonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_ATTACKING = SynchedEntityData.defineId(MegalodonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation ANIM_SWIM = RawAnimation.begin().thenLoop("animation.megalodon.swim");
    private static final RawAnimation ANIM_BITE = RawAnimation.begin().thenPlay("animation.megalodon.bite");
    private static final RawAnimation ANIM_SEDATED = RawAnimation.begin().thenLoop("animation.megalodon.sedated");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int biteCooldown = 0;
    private int sedatedHoldTicks = 0;

    public MegalodonEntity(EntityType<? extends MegalodonEntity> type, Level level) {
        super(type, level);
        this.xpReward = 35;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 110.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.42);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SEDATION, 0.0f);
        this.entityData.define(DATA_ATTACKING, false);
    }

    @Override public float getSedation() { return this.entityData.get(DATA_SEDATION); }
    @Override public float getMaxSedation() { return 120.0f; }
    @Override public boolean isFullySedated() { return getSedation() >= getMaxSedation(); }
    @Override public String getSpeciesDisplayName() { return "Megalodon"; }
    @Override public String getSpeciesId() { return "megalodon"; }

    private boolean isImmobilized() {
        MobEffectInstance eff = getEffect(ModEffects.SEDATED.get());
        return isFullySedated() || (eff != null && eff.getAmplifier() >= 1);
    }

    @Override
    public void addSedation(float amount) {
        float next = Math.min(getMaxSedation(), getSedation() + amount);
        this.entityData.set(DATA_SEDATION, next);
        if (next >= getMaxSedation()) {
            this.sedatedHoldTicks = 360;
            this.addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), 400, 2));
        } else if (next >= getMaxSedation() * 0.45f) {
            this.addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), 240, 1));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (sedatedHoldTicks > 0) {
            sedatedHoldTicks--;
        } else if (getSedation() > 0f) {
            this.entityData.set(DATA_SEDATION, Math.max(0f, getSedation() - 0.08f));
        }
        if (biteCooldown > 0) biteCooldown--;
        if (isImmobilized()) {
            setDeltaMovement(Vec3.ZERO);
            setTarget(null);
            getNavigation().stop();
            this.entityData.set(DATA_ATTACKING, false);
            return;
        }
        Player target = level().getNearestPlayer(this, 42.0);
        if (target != null && !target.isCreative()) {
            Vec3 toTarget = new Vec3(target.getX() - getX(), (OceanWeatherEngine.SEA_LEVEL - 1.5) - getY(), target.getZ() - getZ());
            double dist = toTarget.length();
            if (dist > 0.2) {
                Vec3 dir = toTarget.normalize();
                double speed = isInWater() ? 0.34 : 0.14;
                if (hasEffect(ModEffects.SEDATED.get())) speed *= 0.35;
                setDeltaMovement(dir.scale(speed));
                setYRot((float) (Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90.0));
                this.yBodyRot = getYRot();
                this.entityData.set(DATA_ATTACKING, dist < 7.5);
                if (dist < 4.5 && biteCooldown <= 0) {
                    if (target.getVehicle() instanceof CustomShipEntity ship) {
                        ship.damageHull(12.0f);
                        ship.applyKrakenSlam(random.nextBoolean() ? 1f : -1f, 9.0f);
                    } else {
                        target.hurt(damageSources().mobAttack(this), 10.0f);
                    }
                    playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.3f, 0.65f);
                    biteCooldown = 36;
                }
            }
        } else {
            double ang = (tickCount * 0.025) + getId();
            setDeltaMovement(Math.cos(ang) * 0.16, ((OceanWeatherEngine.SEA_LEVEL - 3.0) - getY()) * 0.08, Math.sin(ang) * 0.16);
            setYRot((float) (Math.toDegrees(ang) - 90.0));
            this.entityData.set(DATA_ATTACKING, false);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ModItems.MEGALODON_TOOTH.get(), 1 + random.nextInt(3));
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putFloat("Sedation", getSedation()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); this.entityData.set(DATA_SEDATION, tag.getFloat("Sedation")); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            if (isImmobilized()) return state.setAndContinue(ANIM_SEDATED);
            if (this.entityData.get(DATA_ATTACKING)) return state.setAndContinue(ANIM_BITE);
            return state.setAndContinue(ANIM_SWIM);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
