package com.abyssalvoyage.entity;

import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.registry.ModEffects;
import com.abyssalvoyage.registry.ModItems;
import com.abyssalvoyage.worldgen.OceanWorldEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * A kraken tentacle that bursts out of the sea beside your ship and slams it, trying to capsize you.
 * It is anchored to a spot in the water and is controlled by its (hidden) {@link KrakenEntity}.
 */
public class KrakenTentacleEntity extends Mob implements GeoEntity, SedatableCreature {
    private static final EntityDataAccessor<Float> DATA_SEDATION = SynchedEntityData.defineId(KrakenTentacleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SLAMMING = SynchedEntityData.defineId(KrakenTentacleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.kraken_tentacle.idle");
    private static final RawAnimation ANIM_SLAM = RawAnimation.begin().thenLoop("animation.kraken_tentacle.slam");
    private static final RawAnimation ANIM_SEDATED = RawAnimation.begin().thenLoop("animation.kraken_tentacle.sedated");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerId;
    private double anchorX, anchorZ;
    private boolean anchored;
    private int life;
    private int slamCooldown = 50;
    private int slamAnim;
    private int retreat;

    public KrakenTentacleEntity(EntityType<? extends KrakenTentacleEntity> type, Level level) {
        super(type, level);
        this.xpReward = 20;
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public void setup(KrakenEntity owner, double x, double z) {
        this.ownerId = owner.getUUID();
        this.anchorX = x;
        this.anchorZ = z;
        this.anchored = true;
    }

    public UUID getOwnerId() { return ownerId; }

    private KrakenEntity owner() {
        if (ownerId == null || !(level() instanceof ServerLevel sl)) return null;
        Entity e = sl.getEntity(ownerId);
        return e instanceof KrakenEntity k && k.isAlive() ? k : null;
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

    @Override
    public void addSedation(float amount) {
        this.entityData.set(DATA_SEDATION, Math.min(getMaxSedation(), getSedation() + amount));
        KrakenEntity k = owner();
        if (k != null) k.addSedation(amount * 0.6f);
        if (isFullySedated()) addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), 420, 2));
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean isPushedByFluid() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        life++;
        KrakenEntity owner = owner();
        if (!anchored) { anchorX = getX(); anchorZ = getZ(); anchored = true; }
        if ((owner == null && life > 40) || life > 900) retreat = Math.max(retreat, 1);
        if (retreat > 0) retreat++;
        double surface = OceanWeatherEngine.sampleWaveHeight(anchorX, anchorZ, level().getGameTime(),
                OceanWorldEvents.getCurrentWeather());
        double rise = Math.min(1.0, life / 36.0);
        double sink = retreat > 0 ? Math.min(1.0, retreat / 30.0) : 0.0;
        double ease = rise * rise * (3 - 2 * rise) * (1.0 - sink);
        boolean limp = isFullySedated();
        double height = limp ? 0.55 : 1.0;
        double sway = Math.sin(tickCount * 0.07 + getId()) * 0.5;
        setDeltaMovement(Vec3.ZERO);
        setPos(anchorX + sway, surface - 5.4 + 4.6 * ease * height, anchorZ + Math.cos(tickCount * 0.05) * 0.4);
        if (retreat > 32) { discard(); return; }

        if (slamAnim > 0) {
            if (--slamAnim == 0) this.entityData.set(DATA_SLAMMING, false);
        }
        if (limp || retreat > 0 || life < 36) return;
        if (slamCooldown > 0) { slamCooldown--; return; }

        CustomShipEntity ship = nearestShip();
        Player victim = null;
        for (Player p : level().players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            double dx = p.getX() - getX(), dz = p.getZ() - getZ();
            if (dx * dx + dz * dz < 20.0 && Math.abs(p.getY() - getY() - 2.0) < 6.0) { victim = p; break; }
        }
        if (ship == null && victim == null) { slamCooldown = 12; return; }
        slam(ship, victim);
    }

    private CustomShipEntity nearestShip() {
        CustomShipEntity best = null;
        double bd = 11.0 * 11.0;
        for (CustomShipEntity s : level().getEntitiesOfClass(CustomShipEntity.class, getBoundingBox().inflate(11.0, 14.0, 11.0))) {
            double d = s.distanceToSqr(this);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    private void slam(CustomShipEntity ship, Player victim) {
        this.entityData.set(DATA_SLAMMING, true);
        slamAnim = 14;
        slamCooldown = 55 + random.nextInt(35);
        playSound(SoundEvents.ELDER_GUARDIAN_HURT, 1.5f, 0.45f);
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, getX(), getY() + 4.0, getZ(), 60, 1.2, 0.6, 1.2, 0.4);
        }
        if (ship != null) {
            Vec3 toShip = ship.position().subtract(position());
            double side = Math.signum(toShip.x * Math.cos(Math.toRadians(ship.getYRot())) + toShip.z * Math.sin(Math.toRadians(ship.getYRot())));
            ship.applyKrakenSlam(side == 0 ? 1f : (float) side, 26.0f);
            ship.impulseAt(position().add(0, 2.0, 0), toShip.normalize().scale(ship.getBody().g.totalMass * 0.6));
        }
        if (victim != null) {
            victim.hurt(damageSources().mobAttack(this), 12.0f);
            Vec3 push = victim.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.2);
            victim.push(push.x, 0.7, push.z);
            victim.hurtMarked = true;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        KrakenEntity k = owner();
        if (k != null && !level().isClientSide) k.hurt(source, amount * 0.7f);
        return r;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason == RemovalReason.DISCARDED && isFullySedated() && !level().isClientSide) {
            KrakenEntity k = owner();
            if (k != null) k.discard();
        }
        super.remove(reason);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(ModItems.KRAKEN_SUCKER.get(), 1 + random.nextInt(2));
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Sedation", getSedation());
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putDouble("AX", anchorX); tag.putDouble("AZ", anchorZ);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_SEDATION, tag.getFloat("Sedation"));
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
        if (tag.contains("AX")) { anchorX = tag.getDouble("AX"); anchorZ = tag.getDouble("AZ"); anchored = true; }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this, "main", 4, state -> {
            if (isFullySedated()) return state.setAndContinue(ANIM_SEDATED);
            if (this.entityData.get(DATA_SLAMMING)) return state.setAndContinue(ANIM_SLAM);
            return state.setAndContinue(ANIM_IDLE);
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
