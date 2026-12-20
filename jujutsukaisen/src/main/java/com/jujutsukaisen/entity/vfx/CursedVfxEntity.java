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
 * Non-colliding GeckoLib 4 animated 3D VFX entity foundation.
 * Renders glowing concentric energy rings and core spheres using custom additive RenderTypes.
 */
public class CursedVfxEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(CursedVfxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(CursedVfxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_MAX_LIFE =
            SynchedEntityData.defineId(CursedVfxEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation SPIN_ANIM =
            RawAnimation.begin().thenLoop("animation.cursed_vfx.pulse_spin");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CursedVfxEntity(EntityType<? extends CursedVfxEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configure(int argbColor, float scale, int maxLifeTicks) {
        this.entityData.set(DATA_COLOR, argbColor);
        this.entityData.set(DATA_SCALE, Math.max(0.1F, scale));
        this.entityData.set(DATA_MAX_LIFE, Math.max(5, maxLifeTicks));
    }

    public int getColor() {
        return this.entityData.get(DATA_COLOR);
    }

    public float getVfxScale() {
        return this.entityData.get(DATA_SCALE);
    }

    public int getMaxLifeTicks() {
        return this.entityData.get(DATA_MAX_LIFE);
    }

    public float getProgress(float partialTick) {
        int max = Math.max(1, getMaxLifeTicks());
        return Math.max(0.0F, Math.min(1.0F, (this.tickCount + partialTick) / max));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_COLOR, 0xFF3CE0FF);
        this.entityData.define(DATA_SCALE, 1.5F);
        this.entityData.define(DATA_MAX_LIFE, 40);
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
        return distanceSqr < 128.0 * 128.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Color")) this.entityData.set(DATA_COLOR, tag.getInt("Color"));
        if (tag.contains("Scale")) this.entityData.set(DATA_SCALE, tag.getFloat("Scale"));
        if (tag.contains("MaxLife")) this.entityData.set(DATA_MAX_LIFE, tag.getInt("MaxLife"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Color", getColor());
        tag.putFloat("Scale", getVfxScale());
        tag.putInt("MaxLife", getMaxLifeTicks());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "vfx_controller", 0,
                state -> state.setAndContinue(SPIN_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
