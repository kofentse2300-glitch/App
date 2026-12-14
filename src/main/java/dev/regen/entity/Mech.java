package dev.regen.entity;

import dev.regen.Abilities;
import dev.regen.Regenesis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The giant built out of the ground you were standing on. */
public class Mech extends PathfinderMob {
    public static final int ASSEMBLE = 50, PUNCH_TIME = 16, STOMP_TIME = 22;

    private static final EntityDataAccessor<Integer> B0 = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> B1 = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> B2 = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> B3 = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);

    /** Client and server both count these down from the entity event. */
    public int punching, stomping;
    private boolean leftPunch;
    public boolean punchLeft() {
        return leftPunch;
    }

    public Mech(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setMaxUpStep(1.6f);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 10);
    }

    public static void rise(ServerPlayer p, List<BlockState> blocks) {
        Mech m = new Mech(Regenesis.MECH.get(), p.level());
        m.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        m.yBodyRot = m.yHeadRot = p.getYRot();
        for (int i = 0; i < 4; i++) m.entityData.set(m.slot(i), Block.getId(blocks.get(i % blocks.size())));
        p.level().addFreshEntity(m);
        p.startRiding(m, true);
    }

    private EntityDataAccessor<Integer> slot(int i) {
        return i == 0 ? B0 : i == 1 ? B1 : i == 2 ? B2 : B3;
    }

    public BlockState block(int i) {
        BlockState s = Block.stateById(entityData.get(slot(i & 3)));
        return s.isAir() ? Blocks.STONE.defaultBlockState() : s;
    }

    public boolean ready() {
        return tickCount > ASSEMBLE;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        for (var a : List.of(B0, B1, B2, B3)) entityData.define(a, 0);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return ready() && getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        setRot(player.getYRot(), player.getXRot() * 0.4f);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float forward = player.zza;
        return new Vec3(player.xxa * 0.6, 0, forward < 0 ? forward * 0.4 : forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    public double getPassengersRidingOffset() {
        return 3.3;
    }

    public void punch() {
        if (!ready() || punching > 0) return;
        leftPunch = !leftPunch;
        punching = PUNCH_TIME;
        level().broadcastEntityEvent(this, (byte) (leftPunch ? 70 : 71));
    }

    public void stomp() {
        if (!ready() || stomping > 0) return;
        stomping = STOMP_TIME;
        level().broadcastEntityEvent(this, (byte) 72);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 70 || id == 71) {
            leftPunch = id == 70;
            punching = PUNCH_TIME;
        } else if (id == 72) stomping = STOMP_TIME;
        else super.handleEntityEvent(id);
    }

    private void smash(Vec3 at, double radius, float damage) {
        ServerLevel level = (ServerLevel) level();
        Entity rider = getFirstPassenger();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(radius))) {
            if (e == this || !Abilities.canHurt(rider, e)) continue;
            e.hurt(rider instanceof Player p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack(this), damage);
            Vec3 push = e.position().subtract(position()).multiply(1, 0, 1).normalize();
            e.setDeltaMovement(push.x * 1.2, 0.6, push.z * 1.2);
            e.hurtMarked = true;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block(0)), at.x, at.y + 0.2, at.z, 90, radius / 3, 0.2, radius / 3, 0.4);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.4, at.z, 2, radius / 4, 0.1, radius / 4, 0);
        level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1, 0.5f);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1, 1.3f);
    }

    @Override
    public void tick() {
        super.tick();
        if (punching > 0) {
            punching--;
            if (!level().isClientSide && punching == PUNCH_TIME - 8)
                smash(position().add(Vec3.directionFromRotation(0, getYRot()).scale(3)), 2.8, 18);
        }
        if (stomping > 0) {
            stomping--;
            if (!level().isClientSide && stomping == STOMP_TIME - 13) smash(position(), 7, 14);
        }
        if (level() instanceof ServerLevel level) {
            if (tickCount < ASSEMBLE) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block(tickCount / 6)), getX(), getY() + 0.2, getZ(), 30, 1.6, 0.1, 1.6, 0.5);
                if (tickCount % 6 == 0) level.playSound(null, blockPosition(), block(tickCount / 6).getSoundType().getPlaceSound(), SoundSource.PLAYERS, 2, 0.5f);
                if (tickCount == 2 && getFirstPassenger() == null) crumble();
            } else {
                if (getFirstPassenger() == null) crumble();
                if (walkAnimation.speed() > 0.2f && tickCount % 11 == 0)
                    level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.PLAYERS, 2, 0.5f);
            }
        }
    }

    /** Falls apart into the blocks it was made from. */
    public void crumble() {
        if (level() instanceof ServerLevel level) {
            for (int i = 0; i < 4; i++)
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block(i)), getX(), getY() + 1 + i, getZ(), 60, 0.8, 0.6, 0.8, 0.2);
            level.playSound(null, blockPosition(), block(0).getSoundType().getBreakSound(), SoundSource.PLAYERS, 3, 0.5f);
            discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && source.getEntity() == getFirstPassenger()) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        ejectPassengers();
        crumble();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        discard();
    }
}
