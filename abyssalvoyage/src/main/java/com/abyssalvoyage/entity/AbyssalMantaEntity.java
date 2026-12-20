package com.abyssalvoyage.entity;

import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.registry.ModEffects;
import com.abyssalvoyage.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AbyssalMantaEntity extends WaterAnimal implements GeoEntity, SedatableCreature {
    private static final EntityDataAccessor<Float> DATA_SEDATION = SynchedEntityData.defineId(AbyssalMantaEntity.class, EntityDataSerializers.FLOAT);
    private static final RawAnimation ANIM_GLIDE = RawAnimation.begin().thenLoop("animation.abyssal_manta.glide");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int sedatedHoldTicks = 0;

    public AbyssalMantaEntity(EntityType<? extends AbyssalMantaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30);
    }

    @Override protected void defineSynchedData() { super.defineSynchedData(); this.entityData.define(DATA_SEDATION, 0.0f); }
    @Override public float getSedation() { return this.entityData.get(DATA_SEDATION); }
    @Override public float getMaxSedation() { return 70.0f; }
    @Override public boolean isFullySedated() { return getSedation() >= getMaxSedation(); }
    @Override public String getSpeciesDisplayName() { return "Abyssal Manta"; }
    @Override public String getSpeciesId() { return "abyssal_manta"; }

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
        if (isImmobilized()) {
            setDeltaMovement(Vec3.ZERO);
            setTarget(null);
            getNavigation().stop();
            return;
        }
        double ang = tickCount * 0.018 + getId() * 0.9;
        setDeltaMovement(Math.cos(ang) * 0.18, ((OceanWeatherEngine.SEA_LEVEL - 4.0) - getY()) * 0.05, Math.sin(ang) * 0.18);
        setYRot((float) (Math.toDegrees(ang) - 90.0));
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ModItems.MYTHIC_FISH.get(), 1);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putFloat("Sedation", getSedation()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); this.entityData.set(DATA_SEDATION, tag.getFloat("Sedation")); }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar c) { c.add(new AnimationController<>(this, "main", 5, s -> s.setAndContinue(ANIM_GLIDE))); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
