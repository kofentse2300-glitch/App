package com.mythicfruits.entity;

import com.mythicfruits.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.UUID;

public class AbilityEffectEntity extends Entity implements GeoEntity {
    private static final RawAnimation ACTIVE_ANIM = RawAnimation.begin().thenLoop("active");
    private static final EntityDataAccessor<String> MODEL_NAME = SynchedEntityData.defineId(AbilityEffectEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> RENDER_SCALE = SynchedEntityData.defineId(AbilityEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> VFX_KIND = SynchedEntityData.defineId(AbilityEffectEntity.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid;
    private float damage = 10.0f;
    private int maxLife = 40;
    private float hitRadius = 2.6f;
    private boolean destroyBlocks = false;
    private boolean pullEnemies = false;

    public AbilityEffectEntity(EntityType<? extends AbilityEffectEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static AbilityEffectEntity spawn(Level level, Player owner, String modelName, String vfxKind,
                                            Vec3 pos, Vec3 velocity, float damage, float scale, int maxLife,
                                            float hitRadius, boolean destroyBlocks, boolean pullEnemies) {
        AbilityEffectEntity e = new AbilityEffectEntity(ModEntities.ABILITY_EFFECT.get(), level);
        e.setPos(pos);
        e.setDeltaMovement(velocity);
        e.ownerUuid = owner.getUUID();
        e.setYRot(owner.getYRot());
        e.setXRot(owner.getXRot());
        e.entityData.set(MODEL_NAME, modelName);
        e.entityData.set(RENDER_SCALE, scale);
        e.entityData.set(VFX_KIND, vfxKind);
        e.damage = damage;
        e.maxLife = maxLife;
        e.hitRadius = hitRadius;
        e.destroyBlocks = destroyBlocks;
        e.pullEnemies = pullEnemies;
        level.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(MODEL_NAME, "elastic_fist");
        this.entityData.define(RENDER_SCALE, 1.0f);
        this.entityData.define(VFX_KIND, "haki_punch");
    }

    public String getModelName() { return this.entityData.get(MODEL_NAME); }
    public float getRenderScale() { return this.entityData.get(RENDER_SCALE); }
    public String getVfxKind() { return this.entityData.get(VFX_KIND); }

    @Override
    public void tick() {
        super.tick();
        Vec3 vel = this.getDeltaMovement();
        this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);

        if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
            spawnTrailParticles(sl);

            AABB box = this.getBoundingBox().inflate(hitRadius);
            List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class, box,
                    le -> le.isAlive() && (ownerUuid == null || !le.getUUID().equals(ownerUuid)));
            for (LivingEntity target : targets) {
                if (this.tickCount % 5 == 1 || maxLife <= 18) {
                    target.hurt(sl.damageSources().magic(), damage);
                    if (pullEnemies) {
                        Vec3 pull = this.position().subtract(target.position()).normalize().scale(0.8);
                        target.setDeltaMovement(pull.x, 0.35, pull.z);
                    } else {
                        Vec3 push = vel.lengthSqr() > 0.01 ? vel.normalize() : target.position().subtract(this.position()).normalize();
                        target.setDeltaMovement(push.x * 1.15, Math.max(0.35, push.y * 0.6), push.z * 1.15);
                    }
                    if ("fire_beam".equals(getVfxKind()) || "magma_surge".equals(getVfxKind()) || "blue_fire_arc".equals(getVfxKind())) {
                        target.setSecondsOnFire(5);
                    }
                }
            }

            if (destroyBlocks && this.tickCount % 2 == 0) {
                BlockPos center = this.blockPosition();
                int r = Math.max(1, (int) Math.min(3, hitRadius * 0.65f));
                for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -1, -r), center.offset(r, 1, r))) {
                    if (!sl.isEmptyBlock(p) && sl.getBlockState(p).getDestroySpeed(sl, p) >= 0 && sl.getBlockState(p).getDestroySpeed(sl, p) < 40.0f) {
                        sl.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }

            if (this.tickCount >= maxLife) {
                sl.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 1, 0.2, 0.2, 0.2, 0);
                this.discard();
            }
        }
    }

    private void spawnTrailParticles(ServerLevel sl) {
        String kind = getVfxKind();
        if (kind.contains("fire") || kind.contains("magma")) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 6, 0.5, 0.5, 0.5, 0.08);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 2, 0.3, 0.3, 0.3, 0.03);
        } else if (kind.contains("blue") || kind.contains("phoenix") || kind.contains("heal")) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 6, 0.5, 0.5, 0.5, 0.05);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 2, 0.4, 0.4, 0.4, 0.03);
        } else if (kind.contains("railgun") || kind.contains("mag") || kind.contains("thunder")) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 8, 0.45, 0.45, 0.45, 0.14);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 3, 0.35, 0.35, 0.35, 0.04);
        } else if (kind.contains("wind") || kind.contains("cyclone")) {
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 5, 0.7, 0.5, 0.7, 0.06);
        } else {
            sl.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 4, 0.4, 0.4, 0.4, 0.06);
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 2, 0.3, 0.3, 0.3, 0.02);
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("model")) entityData.set(MODEL_NAME, tag.getString("model"));
        if (tag.contains("scale")) entityData.set(RENDER_SCALE, tag.getFloat("scale"));
        maxLife = tag.contains("maxLife") ? tag.getInt("maxLife") : 40;
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("model", getModelName());
        tag.putFloat("scale", getRenderScale());
        tag.putInt("maxLife", maxLife);
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "active_controller", 0, state -> {
            state.getController().setAnimation(ACTIVE_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
