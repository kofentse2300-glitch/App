package com.portalgun.entity;

import com.portalgun.core.PortalColor;
import com.portalgun.core.PortalData;
import com.portalgun.core.PortalManager;
import com.portalgun.core.PortalPlacement;
import com.portalgun.network.ModNetwork;
import com.portalgun.network.S2CPortalFizzlePacket;
import com.portalgun.registry.ModEntities;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.UUID;

/**
 * Fast, glowing, zero-gravity energy bolt fired from the Portal Gun barrel.
 * Performs a continuous swept block raycast each tick so it never tunnels through
 * thin walls, and spawns the portal cleanly on impact (or fizzles if invalid).
 */
public class PortalBoltEntity extends Entity {
    public static final double SPEED = 6.2;
    private static final int MAX_AGE = 26; // ~160 blocks max range

    private static final EntityDataAccessor<Integer> DATA_COLOR =
        SynchedEntityData.defineId(PortalBoltEntity.class, EntityDataSerializers.INT);

    private UUID ownerId;
    private Direction shooterFacing = Direction.NORTH;

    public PortalBoltEntity(EntityType<? extends PortalBoltEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public PortalBoltEntity(Level level, UUID ownerId, PortalColor color,
                            Vec3 start, Vec3 direction, Direction shooterFacing) {
        this(ModEntities.PORTAL_BOLT.get(), level);
        this.ownerId = ownerId;
        this.shooterFacing = shooterFacing;
        this.entityData.set(DATA_COLOR, color.id);
        this.setPos(start.x, start.y, start.z);
        this.xo = start.x;
        this.yo = start.y;
        this.zo = start.z;
        Vec3 dir = direction.normalize();
        this.setDeltaMovement(dir.scale(SPEED));
    }

    public PortalColor getPortalColor() {
        return PortalColor.byId(this.entityData.get(DATA_COLOR));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_COLOR, PortalColor.BLUE.id);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > MAX_AGE) {
            this.discard();
            return;
        }
        Vec3 pos = this.position();
        Vec3 vel = this.getDeltaMovement();
        Vec3 next = pos.add(vel);

        if (this.level().isClientSide) {
            PortalColor c = getPortalColor();
            DustParticleOptions dust = new DustParticleOptions(new Vector3f(c.r, c.g, c.b), 1.05f);
            DustParticleOptions core = new DustParticleOptions(new Vector3f(c.hotR, c.hotG, c.hotB), 0.72f);
            int steps = 5;
            for (int i = 0; i < steps; i++) {
                double f = i / (double) steps;
                double px = pos.x + vel.x * f;
                double py = pos.y + vel.y * f;
                double pz = pos.z + vel.z * f;
                this.level().addParticle(i % 2 == 0 ? dust : core, px, py, pz, 0, 0, 0);
            }
            this.setPos(next.x, next.y, next.z);
            return;
        }

        BlockHitResult hit = this.level().clip(new ClipContext(
            pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this
        ));
        if (hit.getType() == HitResult.Type.BLOCK) {
            onImpact(hit);
            this.discard();
            return;
        }
        this.setPos(next.x, next.y, next.z);
    }

    private void onImpact(BlockHitResult hit) {
        if (!(this.level() instanceof ServerLevel level) || this.ownerId == null) return;
        PortalColor color = getPortalColor();
        PortalData opposite = PortalManager.getOwned(level, this.ownerId, color.opposite());
        PortalData placed = PortalPlacement.tryCreate(
            level, this.ownerId, color, hit.getBlockPos(), hit.getDirection(),
            hit.getLocation(), this.shooterFacing, opposite
        );
        Vec3 loc = hit.getLocation();
        Vec3 normal = new Vec3(hit.getDirection().getStepX(), hit.getDirection().getStepY(), hit.getDirection().getStepZ());
        if (placed != null) {
            PortalManager.placePortal(level, placed);
            level.playSound(null, placed.getCenter().x, placed.getCenter().y, placed.getCenter().z,
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.45f, color.firePitch + 0.35f);
            level.playSound(null, placed.getCenter().x, placed.getCenter().y, placed.getCenter().z,
                SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.55f, color.firePitch);
        } else {
            ModNetwork.CHANNEL.send(
                PacketDistributor.DIMENSION.with(level::dimension),
                new S2CPortalFizzlePacket(loc, normal, color, false)
            );
            level.playSound(null, loc.x, loc.y, loc.z,
                SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.28f, 1.85f);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) this.ownerId = tag.getUUID("Owner");
        this.entityData.set(DATA_COLOR, tag.getInt("Color"));
        this.shooterFacing = Direction.from3DDataValue(tag.getInt("Facing"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerId != null) tag.putUUID("Owner", this.ownerId);
        tag.putInt("Color", this.entityData.get(DATA_COLOR));
        tag.putInt("Facing", this.shooterFacing.get3DDataValue());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0 * 160.0;
    }
}
