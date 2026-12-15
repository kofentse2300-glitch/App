package com.tidalwave.surfmod.entity;

import com.tidalwave.surfmod.network.ModNetwork;
import com.tidalwave.surfmod.network.SurfStateSyncPacket;
import com.tidalwave.surfmod.physics.SurfPhysics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public abstract class AbstractSurfboardEntity extends Entity {

    public enum SurfAnimState {
        IDLE,
        PADDLE,
        RIDE,
        BARREL_TUCK,
        CARVE_LEFT,
        CARVE_RIGHT,
        TRICK_360,
        KICKFLIP,
        BIZARRE_RIDE,
        WIPEOUT
    }

    private static final EntityDataAccessor<Integer> DATA_ANIM_STATE =
            SynchedEntityData.defineId(AbstractSurfboardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_BOARD_PITCH =
            SynchedEntityData.defineId(AbstractSurfboardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BOARD_ROLL =
            SynchedEntityData.defineId(AbstractSurfboardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_PRO_SHORTBOARD =
            SynchedEntityData.defineId(AbstractSurfboardEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IN_BARREL =
            SynchedEntityData.defineId(AbstractSurfboardEntity.class, EntityDataSerializers.BOOLEAN);

    /** Height of the deck above the entity origin; the rider's feet go here. */
    private static final double DECK_HEIGHT = 0.20;
    /** Server drops stale inputs after this many ticks without a packet (screen opened, lag, etc). */
    private static final int INPUT_TIMEOUT_TICKS = 5;

    protected float inputForward;
    protected float inputSteer;
    protected boolean inputPump;
    protected boolean inputBarrelTuck;
    protected int inputAge;
    protected int trickTicksRemaining;
    protected int wipeoutTicksRemaining;
    protected int barrelTicks;
    protected int trickScore;
    protected double lastContact;

    /** Smoothed attitude + wipeout accumulator carried between ticks. */
    protected final SurfPhysics.Body body = new SurfPhysics.Body();

    private int lastSentState = -1;
    private boolean lastSentBarrel;
    private int lastSentScore = -1;
    private int ticksSinceSync;

    protected AbstractSurfboardEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ANIM_STATE, SurfAnimState.IDLE.ordinal());
        this.entityData.define(DATA_BOARD_PITCH, 0.0f);
        this.entityData.define(DATA_BOARD_ROLL, 0.0f);
        this.entityData.define(DATA_PRO_SHORTBOARD, false);
        this.entityData.define(DATA_IN_BARREL, false);
    }

    public SurfAnimState getAnimState() {
        int ord = Mth.clamp(this.entityData.get(DATA_ANIM_STATE), 0, SurfAnimState.values().length - 1);
        return SurfAnimState.values()[ord];
    }

    public void setAnimState(SurfAnimState state) {
        this.entityData.set(DATA_ANIM_STATE, state.ordinal());
    }

    /** Positive = nose down, degrees. */
    public float getBoardPitch() { return this.entityData.get(DATA_BOARD_PITCH); }
    /** Positive = right rail down, degrees. */
    public float getBoardRoll() { return this.entityData.get(DATA_BOARD_ROLL); }
    public boolean isProShortboard() { return this.entityData.get(DATA_PRO_SHORTBOARD); }
    public void setProShortboard(boolean pro) { this.entityData.set(DATA_PRO_SHORTBOARD, pro); }
    public boolean isInBarrel() { return this.entityData.get(DATA_IN_BARREL); }
    public int getTrickScore() { return trickScore; }

    /** The player riding the board, if any. (Deliberately not the "controlling passenger": see tick().) */
    protected Player getRider() {
        return this.getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    /** The rider stands on the board; the animation layer supplies the pose. */
    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (!this.hasPassenger(passenger)) return;
        double y = this.getY() + DECK_HEIGHT;
        if (getAnimState() == SurfAnimState.BARREL_TUCK) {
            y -= 0.12;
        }
        callback.accept(passenger, this.getX(), y, this.getZ());
        if (passenger instanceof LivingEntity living) {
            living.setYBodyRot(this.getYRot());
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    public void applyClientControl(float forward, float steer, boolean pump, boolean barrelTuck, int trickRequest) {
        this.inputAge = 0;
        this.inputForward = Mth.clamp(forward, -1.0f, 1.0f);
        this.inputSteer = Mth.clamp(steer, -1.0f, 1.0f);
        this.inputPump = pump;
        this.inputBarrelTuck = barrelTuck;

        if (trickRequest > 0 && getRider() != null && this.trickTicksRemaining <= 0 && this.wipeoutTicksRemaining <= 0) {
            this.trickTicksRemaining = 18;
            SurfAnimState chosen = trickRequest == 1 ? SurfAnimState.TRICK_360 : SurfAnimState.KICKFLIP;
            setAnimState(chosen);
            this.trickScore += (chosen == SurfAnimState.KICKFLIP ? 350 : 250);
            if (this.lastContact > 0.5) { // only pop off the surface, no double-jumping in the air
                Vec3 vel = this.getDeltaMovement();
                this.setDeltaMovement(vel.x, Math.max(vel.y, 0.46), vel.z);
            }
            this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.7f, 1.35f);
        }
    }

    /** Subclass: sample its surface, call {@link #runPhysics}, and handle extras (launches etc.). */
    protected abstract void stepSurfPhysics(Player rider);

    protected abstract SurfPhysics.Params physicsParams();

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) {
            // Position and motion come from the server (the board is not client-controlled), so the
            // client only adds particles. Moving here as well would fight the server's updates.
            spawnSurfaceSpray();
            return;
        }

        Player rider = getRider();
        if (rider == null || ++this.inputAge > INPUT_TIMEOUT_TICKS) {
            this.inputForward = 0.0f;
            this.inputSteer = 0.0f;
            this.inputPump = false;
            this.inputBarrelTuck = false;
        }

        if (this.wipeoutTicksRemaining > 0) {
            this.wipeoutTicksRemaining--;
            setAnimState(SurfAnimState.WIPEOUT);
        } else if (this.trickTicksRemaining > 0) {
            this.trickTicksRemaining--;
        }

        stepSurfPhysics(rider);

        this.move(MoverType.SELF, this.getDeltaMovement());

        Vec3 after = this.getDeltaMovement();
        if (this.verticalCollision) {
            double vy = after.y < 0.0 ? 0.0 : after.y;
            // sliding on dry land: lose speed quickly
            double fric = this.lastContact < 0.1 ? 0.7 : 1.0;
            after = new Vec3(after.x * fric, vy, after.z * fric);
        }
        if (this.horizontalCollision) {
            after = new Vec3(after.x * 0.4, after.y, after.z * 0.4);
        }
        this.setDeltaMovement(after);

        syncToTrackers(rider);
    }

    private void syncToTrackers(Player rider) {
        if (rider == null) {
            this.lastSentState = -1;
            return;
        }
        int state = getAnimState().ordinal();
        boolean barrel = isInBarrel();
        this.ticksSinceSync++;
        if (state != lastSentState || barrel != lastSentBarrel || trickScore != lastSentScore || ticksSinceSync >= 5) {
            this.lastSentState = state;
            this.lastSentBarrel = barrel;
            this.lastSentScore = trickScore;
            this.ticksSinceSync = 0;
            ModNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this),
                    new SurfStateSyncPacket(this.getId(), rider.getId(), state, barrel, this.trickScore,
                            (float) this.getDeltaMovement().horizontalDistance() * 20.0f));
        }
    }

    /** Copies entity state into the physics body, steps it, and writes the result back. */
    protected SurfPhysics.Outcome runPhysics(SurfPhysics.Surface surface, SurfPhysics.Params params, Player rider) {
        SurfPhysics.Body b = this.body;
        Vec3 vel = this.getDeltaMovement();
        b.x = this.getX(); b.y = this.getY(); b.z = this.getZ();
        b.vx = vel.x; b.vy = vel.y; b.vz = vel.z;
        b.yawDeg = this.getYRot();

        SurfPhysics.Controls c = new SurfPhysics.Controls();
        c.rider = rider != null;
        c.forward = this.inputForward;
        c.steer = this.inputSteer;
        c.pump = this.inputPump;
        c.tuck = this.inputBarrelTuck;

        SurfPhysics.Outcome out = SurfPhysics.step(b, surface, params, c);

        this.setYRot(b.yawDeg);
        this.setDeltaMovement(b.vx, b.vy, b.vz);
        this.lastContact = out.contact;

        boolean inBarrel = out.inBarrel;
        if (inBarrel) {
            this.barrelTicks++;
            this.trickScore += 4;
        }
        syncOrientation(b.pitchDeg, b.rollDeg, inBarrel);

        if (rider != null && out.wipeout) {
            triggerWipeout(rider);
        }
        return out;
    }

    /** Picks the animation for the current situation unless a trick or wipeout is playing. */
    protected void chooseAnimState(Player rider, double speed, boolean bizarre) {
        if (this.wipeoutTicksRemaining > 0 || this.trickTicksRemaining > 0) return;
        if (rider == null) {
            setAnimState(SurfAnimState.IDLE);
        } else if (this.inputBarrelTuck || (!bizarre && isInBarrel())) {
            setAnimState(SurfAnimState.BARREL_TUCK);
        } else if (this.inputSteer < -0.25f) {
            setAnimState(SurfAnimState.CARVE_LEFT);
        } else if (this.inputSteer > 0.25f) {
            setAnimState(SurfAnimState.CARVE_RIGHT);
        } else if (bizarre) {
            setAnimState(SurfAnimState.BIZARRE_RIDE);
        } else if (speed < 0.14) {
            setAnimState(SurfAnimState.PADDLE);
        } else {
            setAnimState(SurfAnimState.RIDE);
        }
    }

    /** Throws the rider off. The final state packet goes out first so the tumble animation still plays. */
    protected void triggerWipeout(Player rider) {
        if (this.wipeoutTicksRemaining > 0) return;
        this.wipeoutTicksRemaining = 36;
        this.trickTicksRemaining = 0;
        this.barrelTicks = 0;
        setAnimState(SurfAnimState.WIPEOUT);
        this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.0f, 0.75f);

        ModNetwork.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this),
                new SurfStateSyncPacket(this.getId(), rider.getId(), SurfAnimState.WIPEOUT.ordinal(), false,
                        this.trickScore, (float) this.getDeltaMovement().horizontalDistance() * 20.0f));

        Vec3 fling = this.getDeltaMovement().scale(0.6).add(0.0, 0.4, 0.0);
        rider.stopRiding();
        rider.setDeltaMovement(fling);
        rider.hurtMarked = true; // make the server push the new velocity to that player's client
    }

    protected void spawnSurfaceSpray() {
        double speed = this.getDeltaMovement().horizontalDistance();
        if (speed > 0.18 && (this.isInWater() || this.isBizarreBoard())) {
            for (int i = 0; i < 2; i++) {
                this.level().addParticle(
                        ParticleTypes.SPLASH,
                        this.getX() + (this.random.nextDouble() - 0.5) * 0.8,
                        this.getY() + 0.12,
                        this.getZ() + (this.random.nextDouble() - 0.5) * 0.8,
                        0.0, 0.08, 0.0
                );
            }
        }
    }

    protected boolean isBizarreBoard() {
        return false;
    }

    protected abstract ItemStack createDropStack();

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        // the rider punching/falling must not pop their own board, and it should not drown
        if (source.getEntity() != null && this.hasPassenger(source.getEntity())) return false;
        if (source.is(DamageTypeTags.IS_DROWNING)) return false;
        if (!this.level().isClientSide && !this.isRemoved()) {
            this.spawnAtLocation(createDropStack());
            this.discard();
        }
        return true;
    }

    protected void syncOrientation(float pitchDeg, float rollDeg, boolean inBarrel) {
        // quantise so tiny float noise doesn't resend the data every tick
        this.entityData.set(DATA_BOARD_PITCH, Math.round(pitchDeg * 2.0f) / 2.0f);
        this.entityData.set(DATA_BOARD_ROLL, Math.round(rollDeg * 2.0f) / 2.0f);
        this.entityData.set(DATA_IN_BARREL, inBarrel);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setProShortboard(tag.getBoolean("ProShortboard"));
        this.trickScore = tag.getInt("TrickScore");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("ProShortboard", isProShortboard());
        tag.putInt("TrickScore", this.trickScore);
    }
}
