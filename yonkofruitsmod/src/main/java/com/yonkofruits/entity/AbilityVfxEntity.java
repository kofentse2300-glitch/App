package com.yonkofruits.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AbilityVfxEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<String> MODEL_ID = SynchedEntityData.defineId(AbilityVfxEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> LIFE_TICKS = SynchedEntityData.defineId(AbilityVfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(AbilityVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COLOR_RGB = SynchedEntityData.defineId(AbilityVfxEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ACTIVE_ANIM = RawAnimation.begin().thenLoop("active");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 drift = Vec3.ZERO;

    public AbilityVfxEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(MODEL_ID, "shockwave_ring");
        this.entityData.define(LIFE_TICKS, 24);
        this.entityData.define(SCALE, 1.0f);
        this.entityData.define(COLOR_RGB, 0xFFFFFFFF);
    }

    public void configure(String modelId, int lifeTicks, float scale, int colorRgb, Vec3 drift) {
        this.entityData.set(MODEL_ID, modelId);
        this.entityData.set(LIFE_TICKS, Math.max(5, lifeTicks));
        this.entityData.set(SCALE, Math.max(0.25f, scale));
        this.entityData.set(COLOR_RGB, colorRgb);
        this.drift = drift == null ? Vec3.ZERO : drift;
    }

    public String getModelId() {
        return this.entityData.get(MODEL_ID);
    }

    public int getLifeTicks() {
        return this.entityData.get(LIFE_TICKS);
    }

    public float getScale() {
        return this.entityData.get(SCALE);
    }

    public int getColorRgb() {
        return this.entityData.get(COLOR_RGB);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.drift.lengthSqr() > 1e-6) {
            this.setPos(this.getX() + drift.x, this.getY() + drift.y, this.getZ() + drift.z);
        }
        if (!this.level().isClientSide && this.tickCount >= this.getLifeTicks()) {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return dist < 128.0 * 128.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("ModelId")) this.entityData.set(MODEL_ID, tag.getString("ModelId"));
        if (tag.contains("LifeTicks")) this.entityData.set(LIFE_TICKS, tag.getInt("LifeTicks"));
        if (tag.contains("Scale")) this.entityData.set(SCALE, tag.getFloat("Scale"));
        if (tag.contains("ColorRgb")) this.entityData.set(COLOR_RGB, tag.getInt("ColorRgb"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("ModelId", getModelId());
        tag.putInt("LifeTicks", getLifeTicks());
        tag.putFloat("Scale", getScale());
        tag.putInt("ColorRgb", getColorRgb());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> {
            state.getController().setAnimation(ACTIVE_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
