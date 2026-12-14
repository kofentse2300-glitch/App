package dev.regen.entity;

import dev.regen.Abilities;
import dev.regen.Regen;
import dev.regen.Regenesis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Optional;
import java.util.UUID;

/** A fired arm that chases a creature and bursts. */
public class RocketArm extends Entity {
    private static final EntityDataAccessor<Integer> PART = SynchedEntityData.defineId(RocketArm.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(RocketArm.class, EntityDataSerializers.OPTIONAL_UUID);

    private LivingEntity target;

    public RocketArm(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void launch(ServerPlayer p, LivingEntity target, int part) {
        RocketArm a = new RocketArm(Regenesis.ROCKET_ARM.get(), p.level());
        a.entityData.set(PART, part);
        a.entityData.set(OWNER, Optional.of(p.getUUID()));
        a.target = target;
        Vec3 look = p.getLookAngle();
        a.setPos(p.getEyePosition().add(look.scale(0.8)).add(0, -0.3, 0));
        a.setDeltaMovement(look.scale(0.7));
        p.level().addFreshEntity(a);
        p.level().playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 2, 0.7f);
    }

    public int part() {
        return entityData.get(PART);
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (level() instanceof ServerLevel level) {
            if (target != null && target.isAlive()) {
                Vec3 want = target.position().add(0, target.getBbHeight() / 2, 0).subtract(position()).normalize();
                v = v.scale(0.65).add(want.scale(0.5));
                v = v.normalize().scale(Math.min(1.3, 0.7 + tickCount * 0.05));
                setDeltaMovement(v);
                hasImpulse = true;
            }
            Vec3 next = position().add(v);
            HitResult wall = level.clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            Entity owner = owner() == null ? null : level.getPlayerByUUID(owner());
            boolean hit = wall.getType() != HitResult.Type.MISS;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(v).inflate(0.35)))
                if (Abilities.canHurt(owner, e)) hit = true;
            Regen.blood(level, getX(), getY(), getZ(), 4, 0.05, 0.03);
            if (hit || tickCount > 100) {
                Abilities.bloodBlast(level, owner instanceof ServerPlayer sp ? sp : null, hit ? wall.getType() != HitResult.Type.MISS ? wall.getLocation() : next : position(), 5, 26);
                discard();
                return;
            }
        }
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(PART, 2);
        entityData.define(OWNER, Optional.empty());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
