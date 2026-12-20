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

import java.util.List;

/**
 * Shark-sized piranha that hunts in packs, chews through player ship hulls,
 * and drops Piranha Fangs & Venom Glands used to craft more Tranquilizer Darts!
 */
public class GiantPiranhaEntity extends WaterAnimal implements GeoEntity, SedatableCreature {
    private static final EntityDataAccessor<Float> DATA_SEDATION = SynchedEntityData.defineId(GiantPiranhaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_CHOMPING = SynchedEntityData.defineId(GiantPiranhaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation ANIM_SWIM = RawAnimation.begin().thenLoop("animation.giant_piranha.swim");
    private static final RawAnimation ANIM_CHOMP = RawAnimation.begin().thenPlay("animation.giant_piranha.chomp");
    private static final RawAnimation ANIM_SEDATED = RawAnimation.begin().thenLoop("animation.giant_piranha.sedated");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int chompCooldown = 0;
    private int sedatedHoldTicks = 0;

    public GiantPiranhaEntity(EntityType<? extends GiantPiranhaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 36.0)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.38);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SEDATION, 0.0f);
        this.entityData.define(DATA_CHOMPING, false);
    }

    @Override public float getSedation() { return this.entityData.get(DATA_SEDATION); }
    @Override public float getMaxSedation() { return 60.0f; }
    @Override public boolean isFullySedated() { return getSedation() >= getMaxSedation(); }
    @Override public String getSpeciesDisplayName() { return "Giant Piranha"; }
    @Override public String getSpeciesId() { return "giant_piranha"; }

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
        if (chompCooldown > 0) chompCooldown--;
        if (isImmobilized()) {
            setDeltaMovement(Vec3.ZERO);
            setTarget(null);
            getNavigation().stop();
            this.entityData.set(DATA_CHOMPING, false);
            return;
        }
        List<CustomShipEntity> ships = level().getEntitiesOfClass(CustomShipEntity.class, getBoundingBox().inflate(28.0));
        if (!ships.isEmpty()) {
            CustomShipEntity ship = ships.get(0);
            Vec3 toShip = new Vec3(ship.getX() - getX(), (ship.getY() - 0.4) - getY(), ship.getZ() - getZ());
            double d = toShip.length();
            if (d > 0.1) {
                double sp = hasEffect(ModEffects.SEDATED.get()) ? 0.09 : 0.28;
                setDeltaMovement(toShip.normalize().scale(sp));
                setYRot((float) (Math.toDegrees(Math.atan2(toShip.z, toShip.x)) - 90.0));
                this.yBodyRot = getYRot();
                this.entityData.set(DATA_CHOMPING, d < 5.0);
                if (d < 4.0 && chompCooldown <= 0) {
                    ship.damageHull(6.5f);
                    playSound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.7f, 1.45f);
                    chompCooldown = 28;
                }
            }
            return;
        }
        Player p = level().getNearestPlayer(this, 26.0);
        if (p != null && !p.isCreative()) {
            Vec3 toP = p.position().subtract(position());
            double d = toP.length();
            if (d > 0.1) {
                setDeltaMovement(toP.normalize().scale(0.26));
                setYRot((float) (Math.toDegrees(Math.atan2(toP.z, toP.x)) - 90.0));
                this.entityData.set(DATA_CHOMPING, d < 4.0);
                if (d < 2.6 && chompCooldown <= 0) {
                    p.hurt(damageSources().mobAttack(this), 6.0f);
                    playSound(SoundEvents.GENERIC_EAT, 1.0f, 1.2f);
                    chompCooldown = 26;
                }
            }
        } else {
            double ang = tickCount * 0.04 + getId() * 1.7;
            setDeltaMovement(Math.cos(ang) * 0.14, ((OceanWeatherEngine.SEA_LEVEL - 2.5) - getY()) * 0.08, Math.sin(ang) * 0.14);
            setYRot((float) (Math.toDegrees(ang) - 90.0));
            this.entityData.set(DATA_CHOMPING, false);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ModItems.PIRANHA_FANG.get(), 2 + random.nextInt(3));
        spawnAtLocation(ModItems.PIRANHA_VENOM_GLAND.get(), 1 + random.nextInt(2));
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putFloat("Sedation", getSedation()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); this.entityData.set(DATA_SEDATION, tag.getFloat("Sedation")); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            if (isImmobilized()) return state.setAndContinue(ANIM_SEDATED);
            if (this.entityData.get(DATA_CHOMPING)) return state.setAndContinue(ANIM_CHOMP);
            return state.setAndContinue(ANIM_SWIM);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
