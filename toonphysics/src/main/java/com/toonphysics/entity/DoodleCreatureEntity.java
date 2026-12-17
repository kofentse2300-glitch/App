package com.toonphysics.entity;

import com.toonphysics.core.CartoonPhysicsManager;
import com.toonphysics.core.ComicWord;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/**
 * A player's freehand 16x16 drawing peeled off a block and brought to life as an
 * extruded 3D voxel buddy with swinging rubber-hose limbs and playful combat AI.
 */
public class DoodleCreatureEntity extends PathfinderMob {
    private static final EntityDataAccessor<CompoundTag> DATA_PIXELS =
            SynchedEntityData.defineId(DoodleCreatureEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> DATA_PEEL =
            SynchedEntityData.defineId(DoodleCreatureEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private byte[] cachedPixels;

    public DoodleCreatureEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 4.5)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        CompoundTag def = new CompoundTag();
        def.putByteArray("px", ShapeRecognizer.stencilCreature());
        this.entityData.define(DATA_PIXELS, def);
        this.entityData.define(DATA_PEEL, 12);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    public void setPixels(byte[] raw) {
        byte[] norm = (raw == null || ShapeRecognizer.isEmpty(raw))
                ? ShapeRecognizer.stencilCreature()
                : ShapeRecognizer.normalize(raw);
        CompoundTag t = new CompoundTag();
        t.putByteArray("px", norm);
        this.entityData.set(DATA_PIXELS, t);
        this.cachedPixels = norm;
    }

    public byte[] getPixels() {
        byte[] px = this.entityData.get(DATA_PIXELS).getByteArray("px");
        if (px.length == ShapeRecognizer.PIXEL_COUNT) {
            cachedPixels = px;
            return px;
        }
        if (cachedPixels == null) cachedPixels = ShapeRecognizer.stencilCreature();
        return cachedPixels;
    }

    public int getPeelTicks() {
        return this.entityData.get(DATA_PEEL);
    }

    public void setOwner(UUID uuid) {
        this.ownerUuid = uuid;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            int peel = getPeelTicks();
            if (peel > 0) {
                this.entityData.set(DATA_PEEL, peel - 1);
                if (peel == 1) {
                    this.level().playSound(null, getX(), getY() + 0.6, getZ(),
                            ModSounds.DOODLE_POP.get(), SoundSource.NEUTRAL, 0.9F, 1.2F);
                }
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean ok = super.doHurtTarget(target);
        if (ok && target instanceof LivingEntity living && !this.level().isClientSide) {
            ServerLevel sl = (ServerLevel) this.level();
            Vec3 push = living.position().subtract(position()).multiply(1, 0, 1);
            if (push.lengthSqr() < 1e-4) push = new Vec3(0, 0, 1);
            CartoonPhysicsManager.launchPinwheel(sl, living, push.normalize().scale(1.15).add(0, 0.58, 0), 30, 2);
            CartoonPhysicsManager.sendWord(sl, living.getX(), living.getY() + 1.3, living.getZ(), ComicWord.POW, 1.05F);
            sl.playSound(null, target.getX(), target.getY() + 0.6, target.getZ(),
                    ModSounds.MALLET_BONK.get(), SoundSource.NEUTRAL, 0.75F, 1.38F);
        }
        return ok;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !this.level().isClientSide) {
            // Happy boing hop!
            Vec3 v = this.getDeltaMovement();
            this.setDeltaMovement(v.x, 0.52, v.z);
            this.level().playSound(null, getX(), getY() + 0.5, getZ(),
                    ModSounds.BOING.get(), SoundSource.NEUTRAL, 0.85F, 1.4F);
            ((ServerLevel) this.level()).sendParticles(ModParticles.TOON_STAR.get(),
                    getX(), getY() + 1.2, getZ(), 5, 0.3, 0.2, 0.3, 0.08);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("pixels", this.entityData.get(DATA_PIXELS));
        tag.putInt("peel", getPeelTicks());
        if (ownerUuid != null) tag.putUUID("owner", ownerUuid);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("pixels")) this.entityData.set(DATA_PIXELS, tag.getCompound("pixels"));
        this.entityData.set(DATA_PEEL, tag.getInt("peel"));
        if (tag.hasUUID("owner")) this.ownerUuid = tag.getUUID("owner");
    }

    private static class FollowOwnerGoal extends Goal {
        private final DoodleCreatureEntity mob;
        private Player owner;

        FollowOwnerGoal(DoodleCreatureEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.ownerUuid == null) return false;
            Player p = mob.level().getPlayerByUUID(mob.ownerUuid);
            if (p == null || p.isSpectator() || mob.distanceToSqr(p) < 12.0) return false;
            this.owner = p;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && mob.distanceToSqr(owner) > 5.0 && mob.distanceToSqr(owner) < 512.0;
        }

        @Override
        public void tick() {
            if (owner == null) return;
            if (mob.distanceToSqr(owner) > 256.0) {
                mob.moveTo(owner.getX() + 1.0, owner.getY(), owner.getZ() + 1.0);
            } else {
                mob.getNavigation().moveTo(owner, 1.2);
            }
        }
    }
}
