package com.abyssalvoyage.entity;

import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.registry.ModEffects;
import com.abyssalvoyage.worldgen.OceanWorldEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Base for the big deep-sea creatures. They are persistent (never vanish by vanilla despawn rules),
 * cruise deep underwater, and only rise when they are actually attacking something.
 */
public abstract class AbyssalSwimmer extends WaterAnimal implements GeoEntity, SedatableCreature {
    protected static final EntityDataAccessor<Float> DATA_SEDATION = SynchedEntityData.defineId(AbyssalSwimmer.class, EntityDataSerializers.FLOAT);
    protected static final EntityDataAccessor<Boolean> DATA_ATTACKING = SynchedEntityData.defineId(AbyssalSwimmer.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    protected final float cruiseDepth;
    protected Vec3 roamTarget;
    protected int roamTimer;
    protected int attackCooldown;
    protected int sedatedHold;

    protected AbyssalSwimmer(EntityType<? extends WaterAnimal> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.cruiseDepth = 10.0f + this.random.nextFloat() * 16.0f;
    }

    // ------------------------------------------------------------------ data

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SEDATION, 0.0f);
        this.entityData.define(DATA_ATTACKING, false);
    }

    @Override public float getSedation() { return this.entityData.get(DATA_SEDATION); }
    @Override public boolean isFullySedated() { return getSedation() >= getMaxSedation(); }
    public boolean isAttackingAnim() { return this.entityData.get(DATA_ATTACKING); }
    protected void setAttackingAnim(boolean v) { if (isAttackingAnim() != v) this.entityData.set(DATA_ATTACKING, v); }

    @Override
    public void addSedation(float amount) {
        float next = Math.min(getMaxSedation(), getSedation() + amount);
        this.entityData.set(DATA_SEDATION, next);
        if (next >= getMaxSedation()) {
            sedatedHold = 400;
            addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), 420, 2));
        } else if (next >= getMaxSedation() * 0.45f) {
            addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), 240, 1));
        }
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public boolean isNoGravity() { return isInWater() || super.isNoGravity(); }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putFloat("Sedation", getSedation()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); this.entityData.set(DATA_SEDATION, tag.getFloat("Sedation")); }

    // ------------------------------------------------------------------ helpers

    public double surfaceY() {
        return OceanWeatherEngine.sampleWaveHeight(getX(), getZ(), level().getGameTime(), OceanWorldEvents.getCurrentWeather());
    }

    protected double floorY(double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        if (!level().hasChunk(bx >> 4, bz >> 4)) return -60;
        return level().getHeight(Heightmap.Types.OCEAN_FLOOR, bx, bz);
    }

    /** Accelerates smoothly toward a world point. */
    protected void steerTo(Vec3 target, double speed, double agility) {
        Vec3 d = target.subtract(position());
        double dist = d.length();
        Vec3 v = getDeltaMovement();
        Vec3 want = dist < 0.4 ? Vec3.ZERO : d.scale(speed / dist);
        setDeltaMovement(v.add(want.subtract(v).scale(agility)));
        faceVelocity();
    }

    protected void faceVelocity() {
        Vec3 v = getDeltaMovement();
        double h = Math.sqrt(v.x * v.x + v.z * v.z);
        if (h > 0.01) {
            float yaw = (float) (Math.toDegrees(Math.atan2(v.z, v.x)) - 90.0);
            setYRot(Mth.rotLerp(0.18f, getYRot(), yaw));
            setXRot(Mth.rotLerp(0.18f, getXRot(), (float) -Math.toDegrees(Math.atan2(v.y, h))));
        }
        this.yBodyRot = getYRot();
        this.yHeadRot = getYRot();
    }

    /** Keeps the creature under the waves unless it is deliberately breaching. */
    protected void confineToWater(boolean allowSurface) {
        Vec3 v = getDeltaMovement();
        double limit = surfaceY() - (allowSurface ? 0.1 : getBbHeight() * 0.6 + 0.4);
        if (getY() + getBbHeight() * 0.5 > limit && v.y > -0.02) {
            setDeltaMovement(v.x, Math.min(v.y, -0.03), v.z);
        }
        double floor = floorY(getX(), getZ());
        if (getY() < floor + 1.5 && v.y < 0.03) {
            setDeltaMovement(getDeltaMovement().x, 0.05, getDeltaMovement().z);
        }
        if (!isInWater() && getY() < surfaceY() - 1.0) {
            // wave troughs can leave the box briefly dry; nudge downward rather than fall
            setDeltaMovement(getDeltaMovement().multiply(1, 0.5, 1));
        }
    }

    protected void roam(double speed) {
        if (roamTarget == null || --roamTimer <= 0 || position().distanceToSqr(roamTarget) < 9.0) {
            double ang = random.nextDouble() * Math.PI * 2;
            double dist = 14 + random.nextDouble() * 18;
            double x = getX() + Math.cos(ang) * dist, z = getZ() + Math.sin(ang) * dist;
            double surf = surfaceY();
            double y = surf - cruiseDepth + (random.nextDouble() - 0.5) * 6;
            y = Math.max(y, floorY(x, z) + 4);
            y = Math.min(y, surf - 4);
            roamTarget = new Vec3(x, y, z);
            roamTimer = 160 + random.nextInt(120);
        }
        steerTo(roamTarget, speed, 0.05);
    }

    protected ServerPlayer nearestPlayer(double range) {
        ServerPlayer best = null;
        double bd = range * range;
        for (ServerPlayer p : ((net.minecraft.server.level.ServerLevel) level()).players()) {
            if (p.isSpectator() || !p.isAlive() || com.abyssalvoyage.worldgen.AbyssalDirector.isSafe(p)) continue;
            double d = p.distanceToSqr(this);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    protected CustomShipEntity nearestShip(double range) {
        List<CustomShipEntity> ships = level().getEntitiesOfClass(CustomShipEntity.class, getBoundingBox().inflate(range));
        CustomShipEntity best = null;
        double bd = Double.MAX_VALUE;
        for (CustomShipEntity s : ships) {
            double d = s.distanceToSqr(this);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    /** The ship a player is riding or standing on/next to, if any. */
    protected CustomShipEntity shipNear(ServerPlayer p) {
        if (p.getVehicle() instanceof CustomShipEntity s) return s;
        List<CustomShipEntity> ships = level().getEntitiesOfClass(CustomShipEntity.class, p.getBoundingBox().inflate(6.0, 8.0, 6.0));
        return ships.isEmpty() ? null : ships.get(0);
    }

    // ------------------------------------------------------------------ tick

    protected abstract void behave();

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (attackCooldown > 0) attackCooldown--;
        if (sedatedHold > 0) {
            sedatedHold--;
        } else if (getSedation() > 0f) {
            this.entityData.set(DATA_SEDATION, Math.max(0f, getSedation() - 0.06f));
        }
        if (isFullySedated() || sedatedHold > 0 && getSedation() >= getMaxSedation() * 0.95f) {
            setAttackingAnim(false);
            Vec3 v = getDeltaMovement().scale(0.9);
            double floor = floorY(getX(), getZ());
            setDeltaMovement(v.x, getY() > floor + 2.5 ? Math.max(v.y, -0.04) : 0.0, v.z);
            return;
        }
        MobEffectInstance eff = getEffect(ModEffects.SEDATED.get());
        double slow = eff != null ? (eff.getAmplifier() >= 1 ? 0.4 : 0.7) : 1.0;
        speedScale = slow;
        behave();
        confineToWater(false);
    }

    protected double speedScale = 1.0;

    @Override
    public void travel(Vec3 input) {
        if (isEffectiveAi() && isInWater()) {
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.93));
        } else {
            super.travel(input);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
