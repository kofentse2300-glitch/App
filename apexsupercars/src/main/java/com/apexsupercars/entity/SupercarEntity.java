package com.apexsupercars.entity;

import com.apexsupercars.ModConfig;
import com.apexsupercars.ModItems;
import com.apexsupercars.ModSounds;
import com.apexsupercars.network.MobFlattenPacket;
import com.apexsupercars.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class SupercarEntity extends Entity {
    public static final float MAX_HEALTH_DEFAULT = 150.0F; // 75 hearts
    public static final float MAX_FUEL = 100.0F;

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FUEL =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_WRECKED =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SPEED =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_STEER =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PITCH =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GODMODE =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_INF_FUEL =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WALL_CLIMB_ENABLED =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SPEED_MULT =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_GEAR =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_NITRO_ACTIVE =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BRAKING =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_DOOR_OPEN =
            SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);

    // Driver inputs (server-side)
    private float inputThrottle = 0f;
    private float inputSteer = 0f;
    private boolean inputBrake = false;
    private boolean inputBoost = false;
    private boolean inputClimb = false;
    private int inputTimeoutTicks = 0;

    // Physics state
    private double forwardSpeed = 0.0;
    private double lateralSpeed = 0.0;
    private int prevGear = 1;
    private int screechCooldown = 0;
    private int hornCooldown = 0;
    private final Map<Integer, Integer> mobCooldowns = new HashMap<>();

    // Client render animation state
    public float wheelSpin = 0f;
    public float prevWheelSpin = 0f;
    public float prevPitch = 0f;
    public float prevRoll = 0f;
    public float prevSteer = 0f;
    public float suspensionBob = 0f;
    public float prevSuspensionBob = 0f;
    public float doorOpen = 0f;
    public float prevDoorOpen = 0f;
    public float wingAngle = 0f;
    public float prevWingAngle = 0f;
    public float scoopOpen = 0f;
    public float prevScoopOpen = 0f;
    public float nitroGlow = 0f;
    public float prevNitroGlow = 0f;
    public float brakeGlow = 0f;
    public float prevBrakeGlow = 0f;
    private int lerpSteps = 0;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private double lerpYRot;

    public SupercarEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.setMaxUpStep(1.05F);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_VARIANT, 0);
        this.entityData.define(DATA_HEALTH, MAX_HEALTH_DEFAULT);
        this.entityData.define(DATA_FUEL, MAX_FUEL);
        this.entityData.define(DATA_WRECKED, false);
        this.entityData.define(DATA_SPEED, 0.0F);
        this.entityData.define(DATA_STEER, 0.0F);
        this.entityData.define(DATA_PITCH, 0.0F);
        this.entityData.define(DATA_ROLL, 0.0F);
        this.entityData.define(DATA_CLIMBING, false);
        this.entityData.define(DATA_GODMODE, false);
        this.entityData.define(DATA_INF_FUEL, false);
        this.entityData.define(DATA_WALL_CLIMB_ENABLED, true);
        this.entityData.define(DATA_SPEED_MULT, 1.0F);
        this.entityData.define(DATA_GEAR, 1);
        this.entityData.define(DATA_NITRO_ACTIVE, false);
        this.entityData.define(DATA_BRAKING, false);
        this.entityData.define(DATA_DOOR_OPEN, 0.0F);
    }

    public SupercarVariant getVariant() { return SupercarVariant.byId(entityData.get(DATA_VARIANT)); }
    public void setVariant(SupercarVariant v) { entityData.set(DATA_VARIANT, v.id); }

    public float getCarMaxHealth() { return ModConfig.COMMON.maxHealth.get().floatValue(); }
    public float getCarHealth() { return entityData.get(DATA_HEALTH); }
    public void setCarHealth(float hp) { entityData.set(DATA_HEALTH, Mth.clamp(hp, 0f, getCarMaxHealth())); }

    public float getFuel() { return entityData.get(DATA_FUEL); }
    public void setFuel(float f) { entityData.set(DATA_FUEL, Mth.clamp(f, 0f, MAX_FUEL)); }

    public boolean isWrecked() { return entityData.get(DATA_WRECKED); }
    public void setWrecked(boolean w) { entityData.set(DATA_WRECKED, w); }

    public float getSpeed() { return entityData.get(DATA_SPEED); }
    public float getSteerAngle() { return entityData.get(DATA_STEER); }
    public float getCarPitch() { return entityData.get(DATA_PITCH); }
    public float getCarRoll() { return entityData.get(DATA_ROLL); }
    public boolean isClimbingWall() { return entityData.get(DATA_CLIMBING); }
    public int getGear() { return entityData.get(DATA_GEAR); }
    public boolean isNitroActive() { return entityData.get(DATA_NITRO_ACTIVE); }
    public boolean isBraking() { return entityData.get(DATA_BRAKING); }
    public float getDoorOpenTarget() { return entityData.get(DATA_DOOR_OPEN); }

    public boolean isGodMode() { return entityData.get(DATA_GODMODE); }
    public void setGodMode(boolean g) { entityData.set(DATA_GODMODE, g); }

    public boolean isInfiniteFuel() { return entityData.get(DATA_INF_FUEL); }
    public void setInfiniteFuel(boolean f) { entityData.set(DATA_INF_FUEL, f); }

    public boolean isWallClimbEnabled() { return entityData.get(DATA_WALL_CLIMB_ENABLED); }
    public void setWallClimbEnabled(boolean w) { entityData.set(DATA_WALL_CLIMB_ENABLED, w); }

    public float getSpeedMult() { return entityData.get(DATA_SPEED_MULT); }
    public void setSpeedMult(float m) { entityData.set(DATA_SPEED_MULT, Mth.clamp(m, 0.25F, 4.0F)); }

    public void setDriverInputs(float throttle, float steer, boolean brake, boolean boost, boolean climb, boolean horn) {
        this.inputThrottle = Mth.clamp(throttle, -1f, 1f);
        this.inputSteer = Mth.clamp(steer, -1f, 1f);
        this.inputBrake = brake;
        this.inputBoost = boost;
        this.inputClimb = climb;
        this.inputTimeoutTicks = 12;
        if (horn && hornCooldown <= 0 && !level().isClientSide) {
            level().playSound(null, blockPosition(), ModSounds.HORN.get(), SoundSource.NEUTRAL, 1.0f, 1.0f);
            hornCooldown = 14;
        }
    }

    @Override
    public void tick() {
        super.tick();
        prevWheelSpin = wheelSpin;
        prevPitch = getCarPitch();
        prevRoll = getCarRoll();
        prevSteer = getSteerAngle();
        prevSuspensionBob = suspensionBob;
        prevDoorOpen = doorOpen;
        prevWingAngle = wingAngle;
        prevScoopOpen = scoopOpen;
        prevNitroGlow = nitroGlow;
        prevBrakeGlow = brakeGlow;

        if (level().isClientSide) {
            if (this.lerpSteps > 0) {
                double nx = this.getX() + (this.lerpX - this.getX()) / this.lerpSteps;
                double ny = this.getY() + (this.lerpY - this.getY()) / this.lerpSteps;
                double nz = this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps;
                float dy = Mth.wrapDegrees((float) this.lerpYRot - this.getYRot());
                this.setYRot(this.getYRot() + dy / this.lerpSteps);
                this.setPos(nx, ny, nz);
                this.lerpSteps--;
            }
            float spd = getSpeed();
            wheelSpin += spd / SupercarPhysics.WHEEL_RADIUS;
            suspensionBob = (float) (Math.sin(wheelSpin * 0.5) * Math.min(0.025, Math.abs(spd) * 0.012));

            // Smooth dihedral door, active wing, roof scoop, nitro & brake rotor springs
            doorOpen = Mth.lerp(0.18f, doorOpen, getDoorOpenTarget());
            float targetWing = isBraking() ? 32.0f : (isNitroActive() ? -14.0f : -Math.min(10.0f, Math.abs(spd) * 3.5f));
            wingAngle = Mth.lerp(0.22f, wingAngle, targetWing);
            float targetScoop = (isNitroActive() || isClimbingWall()) ? 16.0f : 0.0f;
            scoopOpen = Mth.lerp(0.20f, scoopOpen, targetScoop);
            nitroGlow = Mth.lerp(0.28f, nitroGlow, isNitroActive() ? 1.0f : 0.0f);
            brakeGlow = Mth.lerp(0.25f, brakeGlow, isBraking() ? 1.0f : 0.0f);

            double rad = Math.toRadians(getYRot());
            double rx = Math.sin(rad) * 2.34;
            double rz = -Math.cos(rad) * 2.34;

            if (isWrecked() && random.nextInt(3) == 0) {
                double fx = -Math.sin(rad) * 1.4;
                double fz = Math.cos(rad) * 1.4;
                level().addParticle(ParticleTypes.LARGE_SMOKE, getX() + fx, getY() + 0.75, getZ() + fz, 0, 0.05, 0);
                if (random.nextInt(3) == 0) {
                    level().addParticle(ParticleTypes.LAVA, getX() + fx, getY() + 0.7, getZ() + fz, 0, 0.04, 0);
                }
            } else {
                if (isNitroActive()) {
                    level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + rx, getY() + 0.46, getZ() + rz, 0, 0.02, 0);
                    if (random.nextInt(2) == 0) {
                        level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX() + rx, getY() + 0.46, getZ() + rz,
                                (random.nextDouble() - 0.5) * 0.08, 0.03, (random.nextDouble() - 0.5) * 0.08);
                    }
                } else if (Math.abs(spd) > 1.6f && random.nextInt(2) == 0) {
                    level().addParticle(ParticleTypes.SMOKE, getX() + rx, getY() + 0.45, getZ() + rz, 0, 0.02, 0);
                }
                if (isClimbingWall()) {
                    level().addParticle(ParticleTypes.CLOUD, getX(), getY() + 0.25, getZ(),
                            (random.nextDouble() - 0.5) * 0.1, -0.05, (random.nextDouble() - 0.5) * 0.1);
                }
                if (isBraking() && Math.abs(spd) > 0.5f && random.nextInt(2) == 0) {
                    level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.18, getZ(), 0, 0.03, 0);
                }
            }
            return;
        }

        // Server-side physics tick
        if (hornCooldown > 0) hornCooldown--;
        if (screechCooldown > 0) screechCooldown--;
        tickMobCooldowns();

        LivingEntity driver = getControllingPassenger();
        if (driver == null || inputTimeoutTicks <= 0) {
            inputThrottle = 0f;
            inputSteer = 0f;
            inputBrake = false;
            inputBoost = false;
            inputClimb = false;
        } else {
            inputTimeoutTicks--;
        }

        boolean hasFuel = isInfiniteFuel() || getFuel() > 0.01f;
        boolean canDrive = driver != null && !isWrecked() && hasFuel;

        float mult = getSpeedMult();
        double baseTop = ModConfig.COMMON.baseTopSpeed.get() * mult;
        double boostTop = ModConfig.COMMON.boostTopSpeed.get() * mult;
        double maxSpeed = (inputBoost && canDrive) ? boostTop : baseTop;

        // Acceleration & Braking
        if (canDrive) {
            if (inputBrake) {
                forwardSpeed *= 0.80;
                if (Math.abs(forwardSpeed) < 0.03) forwardSpeed = 0;
            } else if (inputThrottle > 0.05f) {
                double accel = inputBoost ? 0.145 * mult : 0.088 * mult;
                // Torque falloff at top end
                double headRoom = Math.max(0.15, 1.0 - (forwardSpeed / Math.max(0.5, maxSpeed)) * 0.65);
                forwardSpeed += accel * headRoom * inputThrottle;
                if (!isInfiniteFuel()) {
                    float burn = ModConfig.COMMON.fuelBurnRate.get().floatValue() * (inputBoost ? 2.1f : 1.0f);
                    setFuel(getFuel() - burn);
                }
            } else if (inputThrottle < -0.05f) {
                if (forwardSpeed > 0.12) {
                    forwardSpeed -= 0.15;
                } else {
                    forwardSpeed = Math.max(-0.85 * mult, forwardSpeed - 0.055 * mult);
                    if (!isInfiniteFuel()) {
                        setFuel(getFuel() - ModConfig.COMMON.fuelBurnRate.get().floatValue() * 0.6f);
                    }
                }
            } else {
                forwardSpeed *= 0.965; // aerodynamic coast drag
            }
        } else {
            forwardSpeed *= 0.94;
        }

        forwardSpeed = Mth.clamp(forwardSpeed, -0.95 * mult, maxSpeed);
        if (Math.abs(forwardSpeed) < 0.008) forwardSpeed = 0.0;

        // Steering & Drift Dynamics
        float targetSteer = canDrive ? inputSteer * 28.0f : 0f;
        float steerLerp = Mth.lerp(0.28f, getSteerAngle(), targetSteer);
        entityData.set(DATA_STEER, steerLerp);

        double absSpeed = Math.abs(forwardSpeed);
        if (absSpeed > 0.03) {
            float speedFactor = (float) Mth.clamp(absSpeed / 0.85, 0.25, 1.0);
            float highSpeedDamp = (float) Mth.clamp(1.12 - (absSpeed / Math.max(1.0, maxSpeed)) * 0.42, 0.55, 1.0);
            float dirSign = forwardSpeed >= 0 ? 1f : -1f;
            // In Minecraft yaw: +yaw turns right (clockwise looking down), -yaw turns left
            // We treat inputSteer > 0 as Left (+X in local), inputSteer < 0 as Right
            float yawDelta = -inputSteer * 4.4f * speedFactor * highSpeedDamp * dirSign;
            setYRot(Mth.wrapDegrees(getYRot() + yawDelta));

            // Drift lateral slip + tire screech
            if (Math.abs(inputSteer) > 0.6f && absSpeed > 1.1) {
                lateralSpeed = Mth.lerp(0.18, lateralSpeed, inputSteer * absSpeed * 0.24);
                if (screechCooldown <= 0 && onGround()) {
                    level().playSound(null, blockPosition(), ModSounds.TIRE_SCREECH.get(), SoundSource.NEUTRAL, 0.55f, 0.95f + random.nextFloat() * 0.12f);
                    screechCooldown = 16;
                }
            } else {
                lateralSpeed *= 0.72;
            }
        } else {
            lateralSpeed *= 0.65;
        }

        // Gear shift audio feedback
        int gear = SupercarPhysics.computeGear(absSpeed, baseTop);
        if (gear > prevGear && absSpeed > 0.45 && canDrive) {
            level().playSound(null, blockPosition(), ModSounds.GEAR_SHIFT.get(), SoundSource.NEUTRAL, 0.65f, 0.95f + gear * 0.06f);
        }
        prevGear = gear;
        entityData.set(DATA_GEAR, gear);

        // Compute horizontal velocity vector
        double rad = Math.toRadians(getYRot());
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double rightX = Math.cos(rad);
        double rightZ = Math.sin(rad);

        double vx = fwdX * forwardSpeed + rightX * lateralSpeed;
        double vz = fwdZ * forwardSpeed + rightZ * lateralSpeed;

        // Ramp (1-3 blocks) & Wall Climb (4+ blocks) Terrain Probing
        double vy = getDeltaMovement().y;
        float targetPitch = (float) (-Mth.clamp((forwardSpeed - getSpeed()) * 14.0, -6.0, 6.0));
        float targetRoll = Mth.clamp(-inputSteer * (float) Math.min(8.0, absSpeed * 3.8), -9.0f, 9.0f);
        boolean climbingNow = false;

        if (canDrive && forwardSpeed > 0.08) {
            double aheadH = SupercarPhysics.probeAheadHeight(level(), getBoundingBox(), fwdX, fwdZ, 1.35 + Math.min(1.0, forwardSpeed * 0.4), 5.5);
            boolean wallAhead = horizontalCollision || SupercarPhysics.hasSolidWallAhead(level(), getBoundingBox(), fwdX, fwdZ, 1.35);

            if (aheadH > 0.12 && aheadH <= 3.15) {
                // 1 to 3 block Ramp Climb: smoothly drive up like an aero ramp!
                double step = Math.min(aheadH + 0.12, 0.68 + forwardSpeed * 0.25);
                vy = Math.max(vy, step * 0.55);
                this.setPos(getX(), getY() + Math.min(aheadH, 0.52), getZ());
                targetPitch = (float) -Mth.clamp(Math.toDegrees(Math.atan2(aheadH, 1.5)), 12.0, 48.0);
                forwardSpeed *= 0.985;
            } else if ((aheadH > 3.15 || wallAhead) && isWallClimbEnabled() && inputClimb) {
                // 4+ block Vertical Wall Climb!
                climbingNow = true;
                double climbVy = Mth.clamp(0.42 + forwardSpeed * 0.38, 0.45, 1.28);
                vy = climbVy;
                // Keep slight forward pressure onto the wall face & crest smoothly
                vx = fwdX * Math.max(0.24, forwardSpeed * 0.35);
                vz = fwdZ * Math.max(0.24, forwardSpeed * 0.35);
                targetPitch = -76.0f;
            }
        }

        // Cresting the top of a wall cleanly
        if (entityData.get(DATA_CLIMBING) && !climbingNow && forwardSpeed > 0.05) {
            vy = Math.max(vy, 0.22);
            vx += fwdX * 0.38;
            vz += fwdZ * 0.38;
        }

        if (!climbingNow) {
            if (!onGround()) {
                vy -= SupercarPhysics.GRAVITY;
            } else if (vy < 0) {
                vy = -0.05;
            }
        }

        entityData.set(DATA_CLIMBING, climbingNow);
        entityData.set(DATA_PITCH, Mth.lerp(0.28f, getCarPitch(), targetPitch));
        entityData.set(DATA_ROLL, Mth.lerp(0.25f, getCarRoll(), targetRoll));

        Vec3 prevPos = position();
        this.setDeltaMovement(vx, vy, vz);
        this.move(MoverType.SELF, getDeltaMovement());

        // Gentle impact check if slammed hard into an unclimbable obstacle when wall climb is disabled
        if (horizontalCollision && !climbingNow && absSpeed > 1.4 && !isWallClimbEnabled()) {
            double actualMove = position().subtract(prevPos).horizontalDistance();
            if (actualMove < absSpeed * 0.25) {
                forwardSpeed *= -0.25;
                level().playSound(null, blockPosition(), ModSounds.CRASH_THUD.get(), SoundSource.NEUTRAL, 0.8f, 1.0f);
            }
        }

        // Sync forward speed
        entityData.set(DATA_SPEED, (float) forwardSpeed);
        entityData.set(DATA_NITRO_ACTIVE, canDrive && inputBoost && forwardSpeed > 0.15);
        entityData.set(DATA_BRAKING, canDrive && (inputBrake || (inputThrottle < -0.05f && forwardSpeed > 0.12)));
        entityData.set(DATA_DOOR_OPEN, (driver == null && Math.abs(forwardSpeed) < 0.05) ? 1.0f : 0.0f);

        // Run over & flatten mobs at speed
        if (absSpeed > 0.26 && !isWrecked()) {
            handleMobRunOver(driver, absSpeed);
        }
    }

    private void tickMobCooldowns() {
        if (mobCooldowns.isEmpty()) return;
        Iterator<Map.Entry<Integer, Integer>> it = mobCooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> e = it.next();
            int next = e.getValue() - 1;
            if (next <= 0) it.remove();
            else e.setValue(next);
        }
    }

    private void handleMobRunOver(@Nullable LivingEntity driver, double absSpeed) {
        List<Entity> hits = level().getEntities(this, getBoundingBox().inflate(0.55, 0.35, 0.55),
                e -> e instanceof LivingEntity && e.isAlive() && !hasPassenger(e));
        for (Entity target : hits) {
            LivingEntity mob = (LivingEntity) target;
            if (mobCooldowns.containsKey(mob.getId())) continue;
            mobCooldowns.put(mob.getId(), 12);

            float dmg = (float) Mth.clamp(8.0 + absSpeed * 11.5, 8.0, 42.0);
            DamageSource src = (driver instanceof Player p)
                    ? damageSources().playerAttack(p)
                    : damageSources().cramming();
            mob.hurt(src, dmg);
            mob.setDeltaMovement(mob.getDeltaMovement().x * 0.15, 0.05, mob.getDeltaMovement().z * 0.15);

            if (level() instanceof ServerLevel sl) {
                ModNetwork.sendFlatten(sl, mob.getId(), 80, mob.getX(), mob.getY(), mob.getZ());
                sl.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + 0.2, mob.getZ(), 8, 0.35, 0.1, 0.35, 0.04);
            }
            level().playSound(null, mob.blockPosition(), ModSounds.MOB_FLATTEN.get(), SoundSource.NEUTRAL, 0.9f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            // Sneak + right-click with Wrench packs car into item
            ItemStack held = player.getItemInHand(hand);
            if (held.is(ModItems.CAR_WRENCH.get())) {
                if (!level().isClientSide) {
                    ItemStack drop = new ItemStack(switch (getVariant()) {
                        case CRIMSON -> ModItems.SUPERCAR_CRIMSON.get();
                        case OBSIDIAN -> ModItems.SUPERCAR_OBSIDIAN.get();
                        case COBALT -> ModItems.SUPERCAR_COBALT.get();
                    });
                    CompoundTag tag = drop.getOrCreateTag();
                    tag.putFloat("CarHealth", getCarHealth());
                    tag.putFloat("CarFuel", getFuel());
                    tag.putBoolean("CarWrecked", isWrecked());
                    if (!player.getInventory().add(drop)) {
                        spawnAtLocation(drop);
                    }
                    discard();
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        }

        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ModItems.REPAIR_KIT.get())) {
            if (!level().isClientSide) {
                if (!isWrecked() && getCarHealth() >= getCarMaxHealth() - 0.1f) {
                    player.displayClientMessage(Component.literal("Supercar armor is already at 75/75 hearts."), true);
                    return InteractionResult.PASS;
                }
                float healed = Math.min(getCarMaxHealth(), getCarHealth() + 75.0f);
                setCarHealth(healed);
                if (isWrecked()) setWrecked(false);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level().playSound(null, blockPosition(), ModSounds.REPAIR_KIT.get(), SoundSource.NEUTRAL, 1.0f, 1.0f);
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.9, getZ(), 14, 0.7, 0.4, 0.7, 0.05);
                }
                player.displayClientMessage(Component.literal(String.format("Repaired! Armor: %.0f / %.0f Hearts", healed / 2f, getCarMaxHealth() / 2f)), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (stack.is(ModItems.FUEL_CAN.get())) {
            if (!level().isClientSide) {
                if (getFuel() >= MAX_FUEL - 0.5f) {
                    player.displayClientMessage(Component.literal("Fuel tank is already full (100%)."), true);
                    return InteractionResult.PASS;
                }
                setFuel(getFuel() + 50.0f);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level().playSound(null, blockPosition(), ModSounds.REFUEL.get(), SoundSource.NEUTRAL, 1.0f, 1.0f);
                player.displayClientMessage(Component.literal(String.format("Refueled! Tank: %.0f%%", getFuel())), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (stack.is(ModItems.CAR_WRENCH.get())) {
            if (!level().isClientSide) {
                player.displayClientMessage(Component.literal(
                        String.format("%s | %.1f/%.0f Hearts | Fuel: %.0f%% | %s",
                                getVariant().displayName, getCarHealth() / 2f, getCarMaxHealth() / 2f, getFuel(),
                                isWrecked() ? "WRECKED (Use Repair Kit)" : "Operational")), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Otherwise mount the car
        if (!level().isClientSide) {
            if (isWrecked()) {
                player.displayClientMessage(Component.literal("Car is WRECKED (0 Hearts)! Use a Repair Kit to fix it."), true);
                return InteractionResult.CONSUME;
            }
            if (getPassengers().isEmpty()) {
                player.startRiding(this);
                level().playSound(null, blockPosition(), ModSounds.ENGINE_START.get(), SoundSource.NEUTRAL, 0.85f, 1.0f);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (isGodMode() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;

        // Allow creative players sneaking or void kill to remove the car cleanly
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
            discard();
            return true;
        }
        if (source.getEntity() instanceof Player p && p.getAbilities().instabuild && p.isSecondaryUseActive()) {
            discard();
            return true;
        }

        // Heavy carbon-kevlar armor plating: mobs & projectiles deal 65% less damage
        float mitigated = amount * 0.35f;
        if (source.getEntity() instanceof Player p && !p.getAbilities().instabuild) {
            mitigated = amount * 0.50f;
        }
        mitigated = Math.max(0.5f, mitigated);

        float nextHp = Math.max(0f, getCarHealth() - mitigated);
        setCarHealth(nextHp);
        markHurt();

        if (nextHp <= 0f && !isWrecked()) {
            setWrecked(true);
            forwardSpeed = 0.0;
            entityData.set(DATA_SPEED, 0f);
            level().playSound(null, blockPosition(), ModSounds.CRASH_THUD.get(), SoundSource.NEUTRAL, 1.1f, 0.8f);
            if (getControllingPassenger() instanceof Player p) {
                p.displayClientMessage(Component.literal("SUPERCAR WRECKED! All 75 hearts depleted — use a Repair Kit!"), true);
            }
        }
        return true;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunc) {
        if (!hasPassenger(passenger)) return;
        // Left-hand drive cockpit seat offset: x=+0.34 (left), y=0.34, z=+0.06
        double rad = Math.toRadians(getYRot());
        double localX = 0.34;
        double localZ = 0.06;
        double wx = localX * Math.cos(rad) - localZ * Math.sin(rad);
        double wz = localX * Math.sin(rad) + localZ * Math.cos(rad);
        double pitchOffset = Math.sin(Math.toRadians(-getCarPitch())) * 0.25;
        moveFunc.accept(passenger, getX() + wx, getY() - 0.68 + pitchOffset, getZ() + wz);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double rad = Math.toRadians(getYRot());
        double sideX = Math.cos(rad) * 1.85;
        double sideZ = Math.sin(rad) * 1.85;
        return new Vec3(getX() + sideX, getY() + 0.2, getZ() + sideZ);
    }

    @Override
    public boolean shouldRiderSit() {
        return true;
    }

    @Override
    public double getPassengersRidingOffset() {
        return -0.68;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity l ? l : null;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return (other.canBeCollidedWith() || other.isPushable()) && !isPassengerOfSameVehicle(other);
    }

    @Override
    public boolean isControlledByLocalInstance() {
        return !this.level().isClientSide;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.lerpX = x;
        this.lerpY = y;
        this.lerpZ = z;
        this.lerpYRot = yRot;
        this.lerpSteps = Math.max(1, Math.min(steps, 3));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setVariant(SupercarVariant.byId(tag.getInt("Variant")));
        setCarHealth(tag.contains("CarHealth") ? tag.getFloat("CarHealth") : getCarMaxHealth());
        setFuel(tag.contains("Fuel") ? tag.getFloat("Fuel") : MAX_FUEL);
        setWrecked(tag.getBoolean("Wrecked"));
        setGodMode(tag.getBoolean("GodMode"));
        setInfiniteFuel(tag.getBoolean("InfiniteFuel"));
        if (tag.contains("WallClimb")) setWallClimbEnabled(tag.getBoolean("WallClimb"));
        if (tag.contains("SpeedMult")) setSpeedMult(tag.getFloat("SpeedMult"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Variant", getVariant().id);
        tag.putFloat("CarHealth", getCarHealth());
        tag.putFloat("Fuel", getFuel());
        tag.putBoolean("Wrecked", isWrecked());
        tag.putBoolean("GodMode", isGodMode());
        tag.putBoolean("InfiniteFuel", isInfiniteFuel());
        tag.putBoolean("WallClimb", isWallClimbEnabled());
        tag.putFloat("SpeedMult", getSpeedMult());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
