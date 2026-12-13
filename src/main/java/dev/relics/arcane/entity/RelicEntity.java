package dev.relics.arcane.entity;

import dev.relics.arcane.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import java.util.*;

/** Base for every magic effect: synced owner, size and charge, and safe helpers. */
public abstract class RelicEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(RelicEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(RelicEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ANGLE = SynchedEntityData.defineId(RelicEntity.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(RelicEntity.class, EntityDataSerializers.BOOLEAN);

    public boolean heldFlag() { return entityData.get(HELD); }

    /** Server: is the owner still holding this relic's move? The answer is synced to clients. */
    protected boolean updateHeld(net.minecraft.world.item.Item item, int... moves) {
        if (!level().isClientSide) {
            boolean h = false;
            for (int m : moves) h |= Casting.isHolding(owner(), (dev.relics.arcane.item.RelicItem) item, m);
            entityData.set(HELD, h);
        }
        return heldFlag();
    }

    protected RelicEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, -1);
        entityData.define(SIZE, 1f);
        entityData.define(ANGLE, 0f);
        entityData.define(HELD, false);
    }

    public void setOwner(Player p) { entityData.set(OWNER, p == null ? -1 : p.getId()); }
    public Player owner() { return level().getEntity(entityData.get(OWNER)) instanceof Player p ? p : null; }
    public float size() { return entityData.get(SIZE); }
    public void setSize(float s) { entityData.set(SIZE, s); }
    public float angle() { return entityData.get(ANGLE); }
    public void setAngle(float a) { entityData.set(ANGLE, a); }

    protected <T extends RelicEntity> T add(ServerLevel level, Player owner, Vec3 pos) {
        setOwner(owner);
        setPos(pos);
        level.addFreshEntity(this);
        @SuppressWarnings("unchecked") T t = (T) this;
        return t;
    }

    protected boolean isTarget(Entity e) {
        return e instanceof LivingEntity l && l.isAlive() && e != owner() && !e.isSpectator();
    }

    protected List<Entity> near(Vec3 c, double r) {
        return level().getEntities(this, new AABB(c, c).inflate(r), e -> e.position().distanceToSqr(c) <= r * r);
    }

    protected void hurt(Entity e, float amount) {
        Player o = owner();
        e.hurt(o == null ? damageSources().magic() : damageSources().indirectMagic(this, o), amount);
    }

    protected static void push(Entity e, Vec3 v) {
        e.setDeltaMovement(e.getDeltaMovement().add(v));
        e.hurtMarked = true;
    }

    protected void sound(SoundEvent s, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), s, SoundSource.PLAYERS, volume, pitch);
    }

    protected void boom(Vec3 at, float power) {
        level().explode(owner(), at.x, at.y, at.z, power,
                ArcaneRelics.GRIEFING.get() ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
    }

    /** Highest solid block with open space above it, searched around y. */
    protected BlockPos surface(int x, int y, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y + 3, z);
        for (int i = 0; i < 8; i++) {
            if (!level().getBlockState(p).isAir() && level().getBlockState(p.above()).isAir()) return p.immutable();
            p.move(0, -1, 0);
        }
        return null;
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 160 * 160; }
}
