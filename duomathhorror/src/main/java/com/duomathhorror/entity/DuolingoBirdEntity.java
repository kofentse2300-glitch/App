package com.duomathhorror.entity;

import com.duomathhorror.network.ModNetworking;
import com.duomathhorror.network.packet.JumpscareS2CPacket;
import com.duomathhorror.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

public class DuolingoBirdEntity extends PathfinderMob {
    public static final int PHASE_PASSIVE = 0;
    public static final int PHASE_HAPPY = 1;
    public static final int PHASE_ANGRY = 2;
    public static final int PHASE_HUNT = 3;
    public static final int PHASE_JUMPSCARE = 4;
    public static final int PHASE_APOLOGY = 5;

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(DuolingoBirdEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANGER =
            SynchedEntityData.defineId(DuolingoBirdEntity.class, EntityDataSerializers.INT);

    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState happyAnimationState = new AnimationState();
    public final AnimationState angryAnimationState = new AnimationState();
    public final AnimationState huntAnimationState = new AnimationState();
    public final AnimationState jumpscareAnimationState = new AnimationState();
    public final AnimationState apologyAnimationState = new AnimationState();

    private int catchDelayTicks = 0;
    private ServerPlayer pendingVictim = null;

    public DuolingoBirdEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 25;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 18.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, PHASE_PASSIVE);
        this.entityData.define(DATA_ANGER, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.38D, true) {
            @Override
            public boolean canUse() {
                return (getPhase() == PHASE_HUNT || getPhase() == PHASE_ANGRY) && super.canUse();
            }
        });
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return getPhase() == PHASE_HUNT && super.canUse();
            }
        });
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    public void setPhase(int phase) {
        this.entityData.set(DATA_PHASE, phase);
    }

    public int getAnger() {
        return this.entityData.get(DATA_ANGER);
    }

    public void setAnger(int anger) {
        this.entityData.set(DATA_ANGER, Math.max(0, Math.min(10, anger)));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            updateClientAnimations();
            spawnIchorParticles();
        } else {
            handleServerCatchJumpscare();
        }
    }

    private void updateClientAnimations() {
        int p = getPhase();
        this.idleAnimationState.animateWhen(p == PHASE_PASSIVE, this.tickCount);
        this.happyAnimationState.animateWhen(p == PHASE_HAPPY, this.tickCount);
        this.angryAnimationState.animateWhen(p == PHASE_ANGRY, this.tickCount);
        this.huntAnimationState.animateWhen(p == PHASE_HUNT, this.tickCount);
        this.jumpscareAnimationState.animateWhen(p == PHASE_JUMPSCARE, this.tickCount);
        this.apologyAnimationState.animateWhen(p == PHASE_APOLOGY, this.tickCount);
    }

    private void spawnIchorParticles() {
        int p = getPhase();
        if (p == PHASE_HUNT || p == PHASE_ANGRY || p == PHASE_JUMPSCARE) {
            for (int i = 0; i < (p == PHASE_HUNT ? 3 : 1); i++) {
                double ox = (this.random.nextDouble() - 0.5D) * 0.9D;
                double oy = 0.6D + this.random.nextDouble() * 1.1D;
                double oz = (this.random.nextDouble() - 0.5D) * 0.9D;
                this.level().addParticle(ParticleTypes.ITEM_SLIME,
                        this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                        0.0D, -0.08D, 0.0D);
                if (this.random.nextFloat() < 0.35F) {
                    this.level().addParticle(ParticleTypes.SQUID_INK,
                            this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                            0.0D, -0.03D, 0.0D);
                }
            }
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        if (target instanceof ServerPlayer player && getPhase() == PHASE_HUNT && catchDelayTicks == 0) {
            // Trigger scary non-graphic jumpscare capture before fatal hit
            setPhase(PHASE_JUMPSCARE);
            this.pendingVictim = player;
            this.catchDelayTicks = 42;
            this.level().playSound(null, player.blockPosition(), ModSounds.JUMPSCARE_SCREECH.get(), SoundSource.HOSTILE, 1.4F, 0.85F);
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new JumpscareS2CPacket(45));
            return false;
        }
        return super.doHurtTarget(target);
    }

    private void handleServerCatchJumpscare() {
        if (catchDelayTicks > 0) {
            catchDelayTicks--;
            if (catchDelayTicks == 0 && pendingVictim != null && pendingVictim.isAlive()) {
                DamageSource src = this.damageSources().mobAttack(this);
                pendingVictim.hurt(src, 999.0F);
                pendingVictim = null;
                this.discard();
            }
        } else if (getPhase() == PHASE_HUNT && this.tickCount % 35 == 0) {
            this.level().playSound(null, this.blockPosition(), ModSounds.HUNT_SQUELCH.get(), SoundSource.HOSTILE, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DuoPhase", getPhase());
        tag.putInt("DuoAnger", getAnger());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("DuoPhase")) setPhase(tag.getInt("DuoPhase"));
        if (tag.contains("DuoAnger")) setAnger(tag.getInt("DuoAnger"));
    }
}
