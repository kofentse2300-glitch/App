package dev.regen.entity;

import dev.regen.Regenesis;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Optional;
import java.util.UUID;

/** A limp body: a mob whose neck you snapped, or the body you walked out of. */
public class Corpse extends Entity {
    public static final int LIFE = 600;

    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(Corpse.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<CompoundTag> LOOK = SynchedEntityData.defineId(Corpse.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Corpse.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MISSING = SynchedEntityData.defineId(Corpse.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SNAPPED = SynchedEntityData.defineId(Corpse.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(Corpse.class, EntityDataSerializers.FLOAT);

    /** Screen-side physics state; unused on the server. */
    public Object client;

    public Corpse(EntityType<?> type, Level level) {
        super(type, level);
    }

    private static Corpse make(ServerLevel level, String kind, Vec3 at, float yaw) {
        Corpse c = new Corpse(Regenesis.CORPSE.get(), level);
        c.entityData.set(KIND, kind);
        c.entityData.set(FACING, yaw);
        c.setPos(at);
        return c;
    }

    public static void ofMob(ServerLevel level, String kind, CompoundTag look, Vec3 at, float yaw, boolean snapped) {
        Corpse c = make(level, kind, at, yaw);
        c.entityData.set(LOOK, look);
        c.entityData.set(SNAPPED, snapped);
        Vec3 forward = Vec3.directionFromRotation(0, yaw + 35).scale(0.25);
        c.setDeltaMovement(forward.x, 0.28, forward.z);
        level.addFreshEntity(c);
    }

    public static void leaveBody(ServerPlayer p, int missing) {
        Corpse c = make(p.serverLevel(), "minecraft:player", p.position(), p.getYRot());
        c.entityData.set(OWNER, Optional.of(p.getUUID()));
        c.entityData.set(MISSING, missing);
        c.setDeltaMovement(0, 0.1, 0);
        p.level().addFreshEntity(c);
    }

    public String kind() {
        return entityData.get(KIND);
    }

    public CompoundTag look() {
        return entityData.get(LOOK);
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    public int missing() {
        return entityData.get(MISSING);
    }

    public boolean snapped() {
        return entityData.get(SNAPPED);
    }

    public float facing() {
        return entityData.get(FACING);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement().add(0, -0.06, 0);
        move(MoverType.SELF, v);
        if (onGround()) v = new Vec3(v.x * 0.6, v.y < -0.3 ? -v.y * 0.25 : 0, v.z * 0.6);
        if (isInWater() || isInLava()) v = new Vec3(v.x * 0.8, v.y * 0.5 + 0.03, v.z * 0.8);
        setDeltaMovement(v);
        if (level() instanceof ServerLevel level) {
            if (tickCount == 12) level.playSound(null, blockPosition(), SoundEvents.ARMOR_STAND_FALL, SoundSource.NEUTRAL, 1.5f, 0.5f);
            if (tickCount > 120 && tickCount % 9 == 0)
                level.sendParticles(ParticleTypes.ASH, getX(), getY() + 0.3, getZ(), 6, 0.4, 0.2, 0.4, 0);
            if (tickCount > LIFE) discard();
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, "minecraft:pig");
        entityData.define(LOOK, new CompoundTag());
        entityData.define(OWNER, Optional.empty());
        entityData.define(MISSING, 0);
        entityData.define(SNAPPED, false);
        entityData.define(FACING, 0f);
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
