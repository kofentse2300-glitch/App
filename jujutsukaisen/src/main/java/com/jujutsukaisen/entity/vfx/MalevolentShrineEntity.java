package com.jujutsukaisen.entity.vfx;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Dedicated GeckoLib 4 animated Malevolent Shrine structure entity.
 * Rises dramatically from the ground with pulsing crimson eyes, bone skulls, and floating seal halo.
 */
public class MalevolentShrineEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(MalevolentShrineEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_MAX_LIFE =
            SynchedEntityData.defineId(MalevolentShrineEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation RISE_AND_IDLE = RawAnimation.begin()
            .thenPlay("animation.malevolent_shrine.rise")
            .thenLoop("animation.malevolent_shrine.idle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MalevolentShrineEntity(EntityType<? extends MalevolentShrineEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configure(float scale, int maxLifeTicks) {
        this.entityData.set(DATA_SCALE, Math.max(0.5F, scale));
        this.entityData.set(DATA_MAX_LIFE, Math.max(20, maxLifeTicks));
    }

    public float getShrineScale() {
        return this.entityData.get(DATA_SCALE);
    }

    public int getMaxLifeTicks() {
        return this.entityData.get(DATA_MAX_LIFE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 1.5F);
        this.entityData.define(DATA_MAX_LIFE, 240);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount >= getMaxLifeTicks()) {
            this.discard();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 220.0 * 220.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Scale")) this.entityData.set(DATA_SCALE, tag.getFloat("Scale"));
        if (tag.contains("MaxLife")) this.entityData.set(DATA_MAX_LIFE, tag.getInt("MaxLife"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Scale", getShrineScale());
        tag.putInt("MaxLife", getMaxLifeTicks());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "shrine_controller", 0,
                state -> state.setAndContinue(RISE_AND_IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
