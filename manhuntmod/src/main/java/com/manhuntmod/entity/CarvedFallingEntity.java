package com.manhuntmod.entity;

import com.manhuntmod.ModEntities;
import com.manhuntmod.ModParticles;
import com.manhuntmod.block.CarvedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Arrays;
import java.util.List;

/**
 * Custom falling physics block/fragment entity with clean 0.68x0.68 clearance
 * so blocks fall straight down without snagging on neighboring edges.
 */
public class CarvedFallingEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> DATA_PAYLOAD =
            SynchedEntityData.defineId(CarvedFallingEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private BlockState cachedState = Blocks.STONE.defaultBlockState();
    private long[] cachedMask = null;
    private List<CarvedBlockEntity.RenderQuad> cachedQuads = null;

    public float rotX, rotZ, prevRotX, prevRotZ;
    private float spinX, spinZ;
    private double startY = 0;
    private int age = 0;

    public CarvedFallingEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
        this.spinX = (level.random.nextFloat() - 0.5F) * 7.0F;
        this.spinZ = (level.random.nextFloat() - 0.5F) * 7.0F;
    }

    public static void spawnFull(ServerLevel level, BlockPos pos, BlockState state) {
        long[] full = new long[64];
        Arrays.fill(full, -1L);
        spawnFragment(level, pos, state, full);
    }

    public static void spawnFragment(ServerLevel level, BlockPos pos, BlockState orig, long[] mask) {
        CarvedFallingEntity e = new CarvedFallingEntity(ModEntities.CARVED_FALLING.get(), level);
        e.setPos(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5);
        e.startY = pos.getY();
        e.setPayload(orig, mask);
        e.setDeltaMovement(0, -0.18, 0);
        level.addFreshEntity(e);
    }

    public void setPayload(BlockState state, long[] mask) {
        this.cachedState = state;
        this.cachedMask = Arrays.copyOf(mask, 64);
        this.cachedQuads = null;
        CompoundTag tag = new CompoundTag();
        tag.put("State", NbtUtils.writeBlockState(state));
        tag.putLongArray("Voxels", this.cachedMask);
        this.entityData.set(DATA_PAYLOAD, tag);
    }

    private void syncFromData() {
        CompoundTag tag = this.entityData.get(DATA_PAYLOAD);
        if (tag.contains("State")) {
            cachedState = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("State"));
        }
        if (tag.contains("Voxels")) {
            cachedMask = tag.getLongArray("Voxels");
        }
    }

    public BlockState getOriginalState() {
        if (cachedMask == null) syncFromData();
        return cachedState;
    }

    public List<CarvedBlockEntity.RenderQuad> getRenderQuads() {
        if (cachedQuads != null) return cachedQuads;
        if (cachedMask == null) syncFromData();
        long[] m = cachedMask;
        if (m == null || m.length < 64) {
            m = new long[64];
            Arrays.fill(m, -1L);
        }
        cachedQuads = CarvedBlockEntity.buildGreedyQuads(m);
        return cachedQuads;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_PAYLOAD, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_PAYLOAD.equals(key)) {
            syncFromData();
            cachedQuads = null;
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        prevRotX = rotX;
        prevRotZ = rotZ;

        if (age > 180) {
            discard();
            return;
        }

        Vec3 vel = this.getDeltaMovement().add(0, -0.055, 0).scale(0.985);
        this.setDeltaMovement(vel);
        this.move(MoverType.SELF, vel);

        if (!this.onGround()) {
            rotX += spinX;
            rotZ += spinZ;
        }

        if (!this.level().isClientSide) {
            ServerLevel sl = (ServerLevel) this.level();
            if (vel.y < -0.14) {
                List<LivingEntity> hits = sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.2));
                for (LivingEntity le : hits) {
                    float dmg = (float) Math.min(14.0, Math.max(6.0, Math.abs(vel.y) * 15.0));
                    le.hurt(this.damageSources().fallingBlock(this), dmg);
                    le.push(0, -0.25, 0);
                }
            }

            // Require at least 3 ticks and actual solid ground beneath before shattering/landing!
            BlockPos below = blockPosition().below();
            boolean hitFloor = this.onGround() && age >= 3 && !sl.getBlockState(below).canBeReplaced();
            if (hitFloor || age > 100) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getOriginalState()),
                        getX(), getY() + 0.25, getZ(), 6, 0.3, 0.15, 0.3, 0.1);
                sl.sendParticles(ModParticles.DEBRIS_CHIP.get(), getX(), getY() + 0.25, getZ(), 4, 0.25, 0.15, 0.25, 0.06);
                sl.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.75F, 0.85F);

                double fellDist = startY - getY();
                BlockPos land = blockPosition();
                // Only settle as a block if it ACTUALLY fell >= 1.5 blocks onto open floor; otherwise shatter cleanly!
                if (fellDist >= 1.5 && isMostlyIntact() && sl.getBlockState(land).canBeReplaced() && sl.random.nextFloat() < 0.35F) {
                    sl.setBlock(land, getOriginalState(), Block.UPDATE_ALL);
                } else if (sl.random.nextFloat() < 0.35F) {
                    Block.dropResources(getOriginalState(), sl, land);
                }
                discard();
            }
        }
    }

    private int countBits() {
        if (cachedMask == null || cachedMask.length < 64) return 4096;
        int c = 0;
        for (long l : cachedMask) c += Long.bitCount(l);
        return c;
    }

    private boolean isMostlyIntact() {
        return countBits() >= 3500;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Payload")) {
            this.entityData.set(DATA_PAYLOAD, tag.getCompound("Payload"));
            syncFromData();
        }
        startY = tag.getDouble("StartY");
        age = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Payload", this.entityData.get(DATA_PAYLOAD));
        tag.putDouble("StartY", startY);
        tag.putInt("Age", age);
    }
}
