package com.toonphysics.entity;

import com.toonphysics.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class RugPullBlockEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_BLOCK_ID =
            SynchedEntityData.defineId(RugPullBlockEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FACING =
            SynchedEntityData.defineId(RugPullBlockEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SURFACE =
            SynchedEntityData.defineId(RugPullBlockEntity.class, EntityDataSerializers.BOOLEAN);

    private int maxLife = 26;
    private int age = 0;

    public RugPullBlockEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_BLOCK_ID, Block.getId(Blocks.DIRT.defaultBlockState()));
        this.entityData.define(DATA_FACING, Direction.NORTH.get3DDataValue());
        this.entityData.define(DATA_SURFACE, true);
    }

    public void configure(BlockState state, Vec3 vel, Direction forward, int lifeTicks, boolean surface) {
        this.entityData.set(DATA_BLOCK_ID, Block.getId(state));
        this.entityData.set(DATA_FACING, forward.get3DDataValue());
        this.entityData.set(DATA_SURFACE, surface);
        this.setDeltaMovement(vel);
        this.maxLife = Math.max(8, lifeTicks);
        this.age = 0;
    }

    public BlockState getBlockState() {
        BlockState s = Block.stateById(this.entityData.get(DATA_BLOCK_ID));
        return s.isAir() ? Blocks.DIRT.defaultBlockState() : s;
    }

    public Direction getForwardFacing() {
        return Direction.from3DDataValue(this.entityData.get(DATA_FACING));
    }

    public boolean isSurfaceLayer() {
        return this.entityData.get(DATA_SURFACE);
    }

    public int getAge() {
        return age;
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.x * 0.96, v.y - 0.055, v.z * 0.96);
        this.move(MoverType.SELF, this.getDeltaMovement());

        if (!this.level().isClientSide) {
            if (age >= maxLife || (this.onGround() && age > 8)) {
                ServerLevel sl = (ServerLevel) this.level();
                // Lower crumbling blocks resettle into open cavity; rolled surface pops in a dust puff
                if (!isSurfaceLayer() && this.onGround()) {
                    BlockPos p = this.blockPosition();
                    if (sl.getBlockState(p).isAir() && sl.isInWorldBounds(p)) {
                        sl.setBlock(p, getBlockState(), 3);
                    }
                } else {
                    sl.sendParticles(ModParticles.TOON_DUST.get(),
                            getX(), getY() + 0.4, getZ(), 2, 0.25, 0.2, 0.25, 0.03);
                }
                this.discard();
            }
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_BLOCK_ID, tag.getInt("blk"));
        this.entityData.set(DATA_FACING, tag.getInt("fac"));
        this.entityData.set(DATA_SURFACE, tag.getBoolean("surf"));
        this.age = tag.getInt("age");
        this.maxLife = tag.contains("max") ? tag.getInt("max") : 24;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("blk", this.entityData.get(DATA_BLOCK_ID));
        tag.putInt("fac", this.entityData.get(DATA_FACING));
        tag.putBoolean("surf", this.entityData.get(DATA_SURFACE));
        tag.putInt("age", age);
        tag.putInt("max", maxLife);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
