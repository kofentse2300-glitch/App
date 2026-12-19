package com.yonkofruits.entity;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.core.FormDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Optional;
import java.util.UUID;

public class TransformationAvatarEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID = SynchedEntityData.defineId(TransformationAvatarEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> MODEL_ID = SynchedEntityData.defineId(TransformationAvatarEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(TransformationAvatarEntity.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public TransformationAvatarEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OWNER_UUID, Optional.empty());
        this.entityData.define(MODEL_ID, "nika_avatar");
        this.entityData.define(SCALE, 1.0f);
    }

    public void bindOwner(Player owner, String modelId, float scale) {
        this.entityData.set(OWNER_UUID, Optional.of(owner.getUUID()));
        this.entityData.set(MODEL_ID, modelId);
        this.entityData.set(SCALE, scale);
        this.setPos(owner.getX(), owner.getY(), owner.getZ());
        this.setYRot(owner.getYRot());
    }

    public Optional<UUID> getOwnerUuid() {
        return this.entityData.get(OWNER_UUID);
    }

    public String getModelId() {
        return this.entityData.get(MODEL_ID);
    }

    public float getScale() {
        return this.entityData.get(SCALE);
    }

    @Override
    public void tick() {
        super.tick();
        Optional<UUID> ownerId = getOwnerUuid();
        if (ownerId.isEmpty()) {
            if (!this.level().isClientSide) this.discard();
            return;
        }
        Player owner = this.level().getPlayerByUUID(ownerId.get());
        if (owner == null || !owner.isAlive()) {
            if (!this.level().isClientSide) this.discard();
            return;
        }
        this.setPos(owner.getX(), owner.getY(), owner.getZ());
        this.yRotO = this.getYRot();
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot() * 0.25f);

        if (!this.level().isClientSide) {
            owner.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                FormDefinition form = cap.state().getActiveForm();
                if (form.avatarModelId().isEmpty()) {
                    this.discard();
                } else {
                    if (!form.avatarModelId().equals(getModelId())) {
                        this.entityData.set(MODEL_ID, form.avatarModelId());
                    }
                    float desiredScale = switch (form.id()) {
                        case "nika_gear3" -> 1.15f;
                        case "nika_gear4_bounce" -> 1.35f;
                        case "nika_gear4_snake" -> 1.2f;
                        case "nika_gear5" -> 1.25f;
                        case "dragon_beast" -> 1.65f;
                        case "magnet_rotten" -> 1.35f;
                        case "phoenix_beast" -> 1.2f;
                        default -> 1.0f;
                    };
                    if (Math.abs(desiredScale - getScale()) > 0.01f) {
                        this.entityData.set(SCALE, desiredScale);
                    }
                }
            });
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return dist < 128.0 * 128.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.entityData.set(OWNER_UUID, Optional.of(tag.getUUID("Owner")));
        if (tag.contains("ModelId")) this.entityData.set(MODEL_ID, tag.getString("ModelId"));
        if (tag.contains("Scale")) this.entityData.set(SCALE, tag.getFloat("Scale"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        getOwnerUuid().ifPresent(id -> tag.putUUID("Owner", id));
        tag.putString("ModelId", getModelId());
        tag.putFloat("Scale", getScale());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            Optional<UUID> ownerId = getOwnerUuid();
            if (ownerId.isPresent()) {
                Player owner = this.level().getPlayerByUUID(ownerId.get());
                if (owner != null && (!owner.onGround() || owner.getAbilities().flying || owner.isSprinting())) {
                    state.getController().setAnimation(FLY_ANIM);
                    return PlayState.CONTINUE;
                }
            }
            state.getController().setAnimation(IDLE_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
