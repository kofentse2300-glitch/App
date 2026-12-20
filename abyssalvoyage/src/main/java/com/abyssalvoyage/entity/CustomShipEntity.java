package com.abyssalvoyage.entity;

import com.abyssalvoyage.client.ClientWeatherState;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.core.ShipPhysicsEngine;
import com.abyssalvoyage.item.ShipItem;
import com.abyssalvoyage.item.ShipwrightWrenchItem;
import com.abyssalvoyage.registry.ModItems;
import com.abyssalvoyage.registry.ModSounds;
import com.abyssalvoyage.worldgen.OceanWorldEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

/**
 * Dynamic multi-block custom ship entity powered by ShipPhysicsEngine.
 * Right-clicking the helm area with the Shipwright Wrench packs the whole vessel
 * cleanly back into the player's inventory as a ShipItem!
 */
public class CustomShipEntity extends Entity implements IEntityAdditionalSpawnData {
    private static final EntityDataAccessor<Float> DATA_PITCH = SynchedEntityData.defineId(CustomShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL = SynchedEntityData.defineId(CustomShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HULL_HP = SynchedEntityData.defineId(CustomShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_MAX_HP = SynchedEntityData.defineId(CustomShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_CAPSIZED = SynchedEntityData.defineId(CustomShipEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_NAME = SynchedEntityData.defineId(CustomShipEntity.class, EntityDataSerializers.STRING);

    private ShipBlueprint blueprint = ShipBlueprint.createStarterRaft();
    private final ShipPhysicsEngine.ShipMotionState motion = new ShipPhysicsEngine.ShipMotionState();
    private float helmThrottle = 0.0f;
    private float helmSteer = 0.0f;
    private int damageFlashTicks = 0;

    public CustomShipEntity(EntityType<? extends CustomShipEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        applyBlueprint(ShipBlueprint.createStarterRaft());
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_PITCH, 0.0f);
        this.entityData.define(DATA_ROLL, 0.0f);
        this.entityData.define(DATA_HULL_HP, 100.0f);
        this.entityData.define(DATA_MAX_HP, 100.0f);
        this.entityData.define(DATA_CAPSIZED, false);
        this.entityData.define(DATA_NAME, "Oak Skiff");
    }

    public void applyBlueprint(ShipBlueprint bp) {
        this.blueprint = bp == null ? ShipBlueprint.createStarterRaft() : bp;
        float maxHp = (float) this.blueprint.getStats().maxHullHp;
        this.entityData.set(DATA_MAX_HP, maxHp);
        this.entityData.set(DATA_HULL_HP, maxHp);
        this.entityData.set(DATA_NAME, this.blueprint.getName());
    }

    public ShipBlueprint getBlueprint() {
        return blueprint;
    }

    public float getPitchDeg() {
        return this.entityData.get(DATA_PITCH);
    }

    public float getRollDeg() {
        return this.entityData.get(DATA_ROLL);
    }

    public float getHullHp() {
        return this.entityData.get(DATA_HULL_HP);
    }

    public float getMaxHullHp() {
        return this.entityData.get(DATA_MAX_HP);
    }

    public boolean isCapsized() {
        return this.entityData.get(DATA_CAPSIZED);
    }

    public String getShipName() {
        return this.entityData.get(DATA_NAME);
    }

    public void setHelmInput(float throttle, float steer) {
        this.helmThrottle = Math.max(-1f, Math.min(1f, throttle));
        this.helmSteer = Math.max(-1f, Math.min(1f, steer));
    }

    public void applyKrakenSlam(float sideSign, float strength) {
        ShipPhysicsEngine.applyKrakenRollImpulse(motion, blueprint.getStats(), sideSign, strength);
        damageHull(9.0f);
        if (!level().isClientSide) {
            level().playSound(null, blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 0.9f, 0.72f);
        }
    }

    public void damageHull(float amount) {
        if (level().isClientSide || amount <= 0f) return;
        float hp = Math.max(0f, getHullHp() - amount);
        this.entityData.set(DATA_HULL_HP, hp);
        this.damageFlashTicks = 12;
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.8, getZ(), 10, 1.2, 0.4, 1.2, 0.15);
            sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.0, getZ(), 6, 0.8, 0.3, 0.8, 0.08);
        }
        if (hp <= 0f) {
            // Hull breached: pack damaged hull back as emergency wreck item or capsize!
            motion.capsized = true;
            this.entityData.set(DATA_CAPSIZED, true);
            this.entityData.set(DATA_HULL_HP, getMaxHullHp() * 0.25f);
            for (Entity p : getPassengers()) {
                if (p instanceof Player pl) {
                    pl.displayClientMessage(Component.literal("§c§lHull breached! §r§eYour ship capsized — repair with planks or wrench the steering wheel!"), true);
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (damageFlashTicks > 0) damageFlashTicks--;

        OceanWeatherEngine.WeatherState weather = level().isClientSide
                ? ClientWeatherState.get()
                : OceanWorldEvents.getCurrentWeather();

        if (!level().isClientSide) {
            if (getControllingPassenger() == null) {
                helmThrottle *= 0.82f;
                helmSteer *= 0.82f;
            }
            motion.x = getX();
            motion.y = getY();
            motion.z = getZ();
            motion.yawDeg = getYRot();
            motion.pitchDeg = getPitchDeg();
            motion.rollDeg = getRollDeg();
            motion.capsized = isCapsized();

            ShipPhysicsEngine.step(
                    motion,
                    blueprint.getStats(),
                    new ShipPhysicsEngine.ControlInput(helmThrottle, helmSteer),
                    weather,
                    level().getGameTime(),
                    1.0
            );

            setPos(motion.x, motion.y, motion.z);
            setDeltaMovement(motion.vx, motion.vy, motion.vz);
            setYRot(motion.yawDeg);
            this.entityData.set(DATA_PITCH, motion.pitchDeg);
            this.entityData.set(DATA_ROLL, motion.rollDeg);
            this.entityData.set(DATA_CAPSIZED, motion.capsized);

            // Wake & sea spray particles when moving fast or during squalls
            double horizSpeed = Math.hypot(motion.vx, motion.vz);
            if (motion.inWater && horizSpeed > 0.14 && level() instanceof ServerLevel sl && tickCount % 2 == 0) {
                sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.15, getZ(), 3, 0.8, 0.1, 0.8, 0.05);

                // V-shaped bow wave: two sprays swept back from the bow, scaled to the hull's real size.
                var hs = blueprint.getStats();
                double yawRad = Math.toRadians(motion.yawDeg);
                double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
                double rx = Math.cos(yawRad), rz = Math.sin(yawRad);
                double bow = hs.maxZ + 0.6;
                double halfBeam = Math.max(0.5, hs.beam * 0.5);
                for (int side = -1; side <= 1; side += 2) {
                    double px = getX() + fx * bow + rx * side * halfBeam * 0.9;
                    double pz = getZ() + fz * bow + rz * side * halfBeam * 0.9;
                    sl.sendParticles(ParticleTypes.SPLASH, px, getY() + 0.25, pz, 2 + (int) (horizSpeed * 6), 0.15, 0.05, 0.15, 0.12);
                    sl.sendParticles(ParticleTypes.BUBBLE_POP, px - fx * 0.8, getY() + 0.1, pz - fz * 0.8, 1, 0.2, 0.0, 0.2, 0.0);
                }
            }

            // Slamming into a trough or pitching hard throws spray over the whole deck.
            if (motion.splash > 0.18 && level() instanceof ServerLevel sl2) {
                var hs2 = blueprint.getStats();
                int n = 4 + (int) (motion.splash * 18.0);
                sl2.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.6, getZ(), n,
                        Math.max(0.6, hs2.beam * 0.45), 0.3, Math.max(0.6, hs2.length * 0.35), 0.18);
                if (motion.splash > 0.5) {
                    sl2.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.9, getZ(), 3,
                            Math.max(0.6, hs2.beam * 0.35), 0.2, Math.max(0.6, hs2.length * 0.3), 0.04);
                }
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof ShipwrightWrenchItem) {
            if (!level().isClientSide) {
                // Right-clicking the steering wheel/helm with the Shipwright Wrench packs the ship back into inventory!
                ItemStack packed = ShipItem.createFromBlueprint(blueprint);
                if (!player.getInventory().add(packed)) {
                    player.drop(packed, false);
                }
                level().playSound(null, blockPosition(), ModSounds.WRENCH_PACK.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
                player.displayClientMessage(Component.literal("§bPacked §f" + blueprint.getName() + " §bback into your inventory."), true);
                this.discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Righting a capsized ship or repairing hull with oak planks
        if (held.is(Items.OAK_PLANKS) || held.is(Items.SPRUCE_PLANKS) || held.is(Items.BIRCH_PLANKS)) {
            if (!level().isClientSide && getHullHp() < getMaxHullHp()) {
                this.entityData.set(DATA_HULL_HP, Math.min(getMaxHullHp(), getHullHp() + 30f));
                this.entityData.set(DATA_CAPSIZED, false);
                motion.capsized = false;
                motion.rollDeg = 0f;
                motion.rollVel = 0f;
                if (!player.getAbilities().instabuild) held.shrink(1);
                level().playSound(null, blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.9f, 1.1f);
                player.displayClientMessage(Component.literal("§aRepaired hull (" + (int) getHullHp() + "/" + (int) getMaxHullHp() + ")"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (player.isShiftKeyDown() && isCapsized()) {
            if (!level().isClientSide) {
                this.entityData.set(DATA_CAPSIZED, false);
                motion.capsized = false;
                motion.rollDeg = 0f;
                motion.rollVel = 0f;
                player.displayClientMessage(Component.literal("§bYou righted the vessel!"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (!level().isClientSide) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunc) {
        if (!hasPassenger(passenger)) return;
        BlockPos helm = blueprint.getHelmOffset();
        double yawRad = Math.toRadians(getYRot());
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);
        double rx = helm.getX() * rightX + helm.getZ() * fwdX;
        double rz = helm.getX() * rightZ + helm.getZ() * fwdZ;
        double ry = helm.getY() + 0.15;
        if (isCapsized()) ry = -0.3;
        moveFunc.accept(passenger, getX() + rx, getY() + ry, getZ() + rz);
    }

    @Override
    public Player getControllingPassenger() {
        Entity first = getFirstPassenger();
        return first instanceof Player p ? p : null;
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
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Blueprint")) {
            applyBlueprint(ShipBlueprint.loadFromTag(tag.getCompound("Blueprint")));
        }
        if (tag.contains("HullHp")) {
            this.entityData.set(DATA_HULL_HP, tag.getFloat("HullHp"));
        }
        this.entityData.set(DATA_PITCH, tag.getFloat("Pitch"));
        this.entityData.set(DATA_ROLL, tag.getFloat("Roll"));
        this.entityData.set(DATA_CAPSIZED, tag.getBoolean("Capsized"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Blueprint", blueprint.saveToTag());
        tag.putFloat("HullHp", getHullHp());
        tag.putFloat("Pitch", getPitchDeg());
        tag.putFloat("Roll", getRollDeg());
        tag.putBoolean("Capsized", isCapsized());
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeNbt(blueprint.saveToTag());
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        if (tag != null) {
            applyBlueprint(ShipBlueprint.loadFromTag(tag));
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(net.minecraft.world.entity.LivingEntity passenger) {
        return new Vec3(getX(), getY() + blueprint.getStats().maxY + 1.5, getZ());
    }
}
