package com.ninjagomod.entity;

import com.ninjagomod.config.NinjagoConfig;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.registry.ModParticles;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

public class SpinjitzuTornadoEntity extends Entity implements GeoEntity {
    private static final RawAnimation SPIN_ANIM = RawAnimation.begin().thenLoop("spin");

    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(SpinjitzuTornadoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ELEMENT_ID =
            SynchedEntityData.defineId(SpinjitzuTornadoEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DARK_MODE =
            SynchedEntityData.defineId(SpinjitzuTornadoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> LIFE_TICKS =
            SynchedEntityData.defineId(SpinjitzuTornadoEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private float damagePerPulse = 4.5F;
    private float vortexRadius = 3.5F;

    public SpinjitzuTornadoEntity(EntityType<? extends SpinjitzuTornadoEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(LivingEntity owner, NinjagoElement element, boolean darkMode, int lifeTicks, float damage, float radius) {
        this.entityData.set(OWNER_ID, owner.getId());
        this.entityData.set(ELEMENT_ID, element.getId());
        this.entityData.set(DARK_MODE, darkMode);
        this.entityData.set(LIFE_TICKS, lifeTicks);
        this.damagePerPulse = damage;
        this.vortexRadius = radius;
        this.setPos(owner.getX(), owner.getY(), owner.getZ());
    }

    public NinjagoElement getElement() {
        return NinjagoElement.byId(this.entityData.get(ELEMENT_ID));
    }

    public boolean isDarkMode() {
        return this.entityData.get(DARK_MODE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OWNER_ID, -1);
        this.entityData.define(ELEMENT_ID, NinjagoElement.FIRE.getId());
        this.entityData.define(DARK_MODE, false);
        this.entityData.define(LIFE_TICKS, 80);
    }

    @Override
    public void tick() {
        super.tick();

        Entity owner = level().getEntity(this.entityData.get(OWNER_ID));
        if (owner instanceof LivingEntity living && living.isAlive()) {
            this.setPos(living.getX(), living.getY(), living.getZ());
        } else if (!level().isClientSide) {
            this.discard();
            return;
        }

        if (level().isClientSide) {
            spawnClientSpiralParticles();
            return;
        }

        int left = this.entityData.get(LIFE_TICKS) - 1;
        this.entityData.set(LIFE_TICKS, left);
        if (left <= 0) {
            this.discard();
            return;
        }

        if (this.tickCount % 5 == 0 && owner instanceof LivingEntity livingOwner) {
            AABB box = this.getBoundingBox().inflate(vortexRadius, 1.8D, vortexRadius);
            List<Entity> targets = level().getEntities(this, box);
            for (Entity target : targets) {
                if (target == livingOwner) continue;
                if (target instanceof Projectile proj && !(proj instanceof ElementalProjectileEntity)) {
                    Vec3 away = proj.position().subtract(this.position()).normalize().scale(0.9D);
                    proj.setDeltaMovement(away.x, 0.25D, away.z);
                    continue;
                }
                if (target instanceof LivingEntity victim && !(victim instanceof LegoNpcEntity npc && npc.getRole() != LegoNpcEntity.NpcRole.TRAINING_DUMMY)) {
                    victim.hurt(level().damageSources().mobAttack(livingOwner), damagePerPulse);
                    applyElementEffect(victim);
                    Vec3 push = victim.position().subtract(this.position()).normalize();
                    victim.push(push.x * 0.35D, 0.18D, push.z * 0.35D);
                }
            }
        }
    }

    private void applyElementEffect(LivingEntity victim) {
        if (isDarkMode()) {
            victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 40, 0));
            return;
        }
        switch (getElement()) {
            case FIRE, GOLDEN -> victim.setSecondsOnFire(3);
            case ICE -> victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
            case LIGHTNING -> victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 40, 0));
            case EARTH -> victim.push(0.0D, 0.22D, 0.0D);
            default -> {}
        }
    }

    private void spawnClientSpiralParticles() {
        boolean mobile = NinjagoConfig.CLIENT.mobilePerformanceMode.get();
        int count = mobile ? 3 : 6;
        SimpleParticleType type = resolveParticle();
        double baseAngle = this.tickCount * 0.75D;
        for (int i = 0; i < count; i++) {
            double h = (i / (double) count) * 2.2D;
            double r = 0.75D + h * 0.65D;
            double angle = baseAngle + i * (Math.PI * 2.0D / count);
            double px = getX() + Math.cos(angle) * r;
            double pz = getZ() + Math.sin(angle) * r;
            level().addParticle(type, px, getY() + h + 0.15D, pz, -Math.sin(angle) * 0.18D, 0.08D, Math.cos(angle) * 0.18D);
        }
    }

    private SimpleParticleType resolveParticle() {
        if (isDarkMode()) return ModParticles.DARKNESS_RIFT.get();
        return switch (getElement()) {
            case FIRE -> ModParticles.FIRE_SPIN.get();
            case LIGHTNING -> ModParticles.LIGHTNING_ARC.get();
            case EARTH -> ModParticles.EARTH_SHARD.get();
            case ICE -> ModParticles.ICE_CRYSTAL.get();
            case GOLDEN -> ModParticles.GOLDEN_ENERGY.get();
            default -> ModParticles.GOLDEN_ENERGY.get();
        };
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(ELEMENT_ID, tag.getString("Element"));
        this.entityData.set(DARK_MODE, tag.getBoolean("DarkMode"));
        this.entityData.set(LIFE_TICKS, tag.getInt("LifeTicks"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Element", getElement().getId());
        tag.putBoolean("DarkMode", isDarkMode());
        tag.putInt("LifeTicks", this.entityData.get(LIFE_TICKS));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "spin_ctrl", 0, state -> {
            state.getController().setAnimation(SPIN_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    public static void spawnElementBurst(ServerLevel level, Vec3 pos, NinjagoElement element, boolean dark, int baseCount) {
        int scaled = Math.max(4, (int) Math.round(baseCount * NinjagoConfig.SERVER.mobileParticleMultiplier.get()));
        SimpleParticleType pt = dark ? ModParticles.DARKNESS_RIFT.get() : switch (element) {
            case FIRE -> ModParticles.FIRE_SPIN.get();
            case LIGHTNING -> ModParticles.LIGHTNING_ARC.get();
            case EARTH -> ModParticles.EARTH_SHARD.get();
            case ICE -> ModParticles.ICE_CRYSTAL.get();
            default -> ModParticles.GOLDEN_ENERGY.get();
        };
        level.sendParticles(pt, pos.x, pos.y, pos.z, scaled, 0.55D, 0.45D, 0.55D, 0.12D);
    }
}
