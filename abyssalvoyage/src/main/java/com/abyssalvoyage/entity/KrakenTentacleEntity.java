package com.abyssalvoyage.entity;

import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.registry.ModEffects;
import com.abyssalvoyage.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Only the Kraken's massive tentacle breaches the ocean surface to coil and slam ships,
 * actively trying to overturn/capsize the player's vessel!
 */
public class KrakenTentacleEntity extends Mob implements GeoEntity, SedatableCreature {
    private static final EntityDataAccessor<Float> DATA_SEDATION = SynchedEntityData.defineId(KrakenTentacleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SLAMMING = SynchedEntityData.defineId(KrakenTentacleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation ANIM_EMERGE = RawAnimation.begin().thenLoop("animation.kraken_tentacle.idle");
    private static final RawAnimation ANIM_SLAM = RawAnimation.begin().thenPlay("animation.kraken_tentacle.slam");
    private static final RawAnimation ANIM_SEDATED = RawAnimation.begin().thenLoop("animation.kraken_tentacle.sedated");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int slamCooldown = 70;
    private int lifetimeTicks = 0;
    private int sedatedHoldTicks = 0;

    public KrakenTentacleEntity(EntityType<? extends KrakenTentacleEntity> type, Level level) {
        super(type, level);
        this.xpReward = 25;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SEDATION, 0.0f);
        this.entityData.define(DATA_SLAMMING, false);
    }

    @Override public float getSedation() { return this.entityData.get(DATA_SEDATION); }
    @Override public float getMaxSedation() { return 100.0f; }
    @Override public boolean isFullySedated() { return getSedation() >= getMaxSedation(); }
    @Override public String getSpeciesDisplayName() { return "Kraken Tentacle"; }
    @Override public String getSpeciesId() { return "kraken_tentacle"; }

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
    public boolean canBreatheUnderwater() { return true; }

    @Override
    public void tick() {
        super.tick();
        lifetimeTicks++;
        double surfaceY = OceanWeatherEngine.SEA_LEVEL - 2.0;
        if (getY() < surfaceY - 0.5 && !isImmobilized()) {
            setPos(getX(), getY() + 0.08, getZ());
        }
        setDeltaMovement(0, 0, 0);
        if (!level().isClientSide) {
            if (sedatedHoldTicks > 0) {
                sedatedHoldTicks--;
            } else if (getSedation() > 0f) {
                this.entityData.set(DATA_SEDATION, Math.max(0f, getSedation() - 0.08f));
            }
            if (lifetimeTicks > 2400 && !isImmobilized()) {
                discard();
                return;
            }
            if (isImmobilized()) {
                this.entityData.set(DATA_SLAMMING, false);
                setTarget(null);
                getNavigation().stop();
                return;
            }
            List<CustomShipEntity> ships = level().getEntitiesOfClass(CustomShipEntity.class, getBoundingBox().inflate(13.0));
            Player nearest = level().getNearestPlayer(this, 16.0);
            if (!ships.isEmpty()) {
                CustomShipEntity ship = ships.get(0);
                double dx = ship.getX() - getX();
                double dz = ship.getZ() - getZ();
                setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
                slamCooldown--;
                this.entityData.set(DATA_SLAMMING, slamCooldown < 16);
                if (slamCooldown <= 0) {
                    float side = ((int) Math.floor(dx + dz)) % 2 == 0 ? 1.0f : -1.0f;
                    ship.applyKrakenSlam(side, 26.0f);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SPLASH, ship.getX(), ship.getY() + 1.0, ship.getZ(), 28, 2.2, 1.0, 2.2, 0.35);
                    }
                    playSound(SoundEvents.GENERIC_SPLASH, 1.6f, 0.55f);
                    slamCooldown = 85;
                }
            } else if (nearest != null && !nearest.isCreative()) {
                double dx = nearest.getX() - getX();
                double dz = nearest.getZ() - getZ();
                setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
                slamCooldown--;
                this.entityData.set(DATA_SLAMMING, slamCooldown < 16);
                if (slamCooldown <= 0 && distanceTo(nearest) < 9.5f) {
                    nearest.hurt(damageSources().mobAttack(this), 6.0f);
                    nearest.push(dx * 0.12, 0.65, dz * 0.12);
                    slamCooldown = 90;
                }
            } else {
                this.entityData.set(DATA_SLAMMING, false);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ModItems.KRAKEN_SUCKER.get(), 1 + random.nextInt(2));
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putFloat("Sedation", getSedation()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); this.entityData.set(DATA_SEDATION, tag.getFloat("Sedation")); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            if (isImmobilized()) return state.setAndContinue(ANIM_SEDATED);
            if (this.entityData.get(DATA_SLAMMING)) return state.setAndContinue(ANIM_SLAM);
            return state.setAndContinue(ANIM_EMERGE);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
