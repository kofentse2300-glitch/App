package com.tacticalarmory.destruction;

import com.tacticalarmory.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class CollapsedStructureEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> DATA_CLUSTER =
            SynchedEntityData.defineId(CollapsedStructureEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> DATA_TILT_X =
            SynchedEntityData.defineId(CollapsedStructureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TILT_Z =
            SynchedEntityData.defineId(CollapsedStructureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SETTLED =
            SynchedEntityData.defineId(CollapsedStructureEntity.class, EntityDataSerializers.BOOLEAN);

    public record BlockPart(BlockPos relPos, BlockState state) {}

    private List<BlockPart> cachedParts = new ArrayList<>();
    private CompoundTag lastDecodedTag = new CompoundTag();

    public float prevTiltX = 0.0F;
    public float prevTiltZ = 0.0F;
    private float angVelX = 0.0F;
    private float angVelZ = 0.0F;
    private float targetRestTiltX = 0.0F;
    private float targetRestTiltZ = 0.0F;
    private int airTicks = 0;
    private int settleDelay = 0;
    private float health = 100.0F;

    public CollapsedStructureEntity(EntityType<? extends CollapsedStructureEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public static CollapsedStructureEntity create(Level level, BlockPos anchor, List<BlockPart> parts, float tipDirX, float tipDirZ) {
        CollapsedStructureEntity entity = new CollapsedStructureEntity(ModEntities.COLLAPSED_STRUCTURE.get(), level);
        entity.setPos(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5);

        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        int maxH = 1;
        for (BlockPart p : parts) {
            CompoundTag pt = new CompoundTag();
            pt.putInt("dx", p.relPos().getX());
            pt.putInt("dy", p.relPos().getY());
            pt.putInt("dz", p.relPos().getZ());
            pt.put("state", NbtUtils.writeBlockState(p.state()));
            list.add(pt);
            if (p.relPos().getY() + 1 > maxH) maxH = p.relPos().getY() + 1;
        }
        tag.put("Parts", list);
        entity.entityData.set(DATA_CLUSTER, tag);
        entity.cachedParts = new ArrayList<>(parts);
        entity.lastDecodedTag = tag;
        entity.health = Math.max(40.0F, parts.size() * 14.0F);

        // Give realistic tipping angular velocity based on bullet impact direction & cluster height
        float heightBoost = Math.min(1.8F, 0.7F + maxH * 0.22F);
        entity.angVelX = tipDirZ * 2.8F * heightBoost;
        entity.angVelZ = -tipDirX * 2.8F * heightBoost;
        entity.targetRestTiltX = tipDirZ * Math.min(82.0F, 18.0F + maxH * 14.0F);
        entity.targetRestTiltZ = -tipDirX * Math.min(82.0F, 18.0F + maxH * 14.0F);
        entity.setDeltaMovement(tipDirX * 0.08, 0.04, tipDirZ * 0.08);
        entity.refreshDimensions();
        return entity;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_CLUSTER, new CompoundTag());
        this.entityData.define(DATA_TILT_X, 0.0F);
        this.entityData.define(DATA_TILT_Z, 0.0F);
        this.entityData.define(DATA_SETTLED, false);
    }

    public List<BlockPart> getBlockParts() {
        CompoundTag current = this.entityData.get(DATA_CLUSTER);
        if (current != lastDecodedTag) {
            lastDecodedTag = current;
            List<BlockPart> parsed = new ArrayList<>();
            ListTag list = current.getList("Parts", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag pt = list.getCompound(i);
                BlockPos rel = new BlockPos(pt.getInt("dx"), pt.getInt("dy"), pt.getInt("dz"));
                BlockState st = NbtUtils.readBlockState(this.level().holderLookup(Registries.BLOCK), pt.getCompound("state"));
                if (!st.isAir()) parsed.add(new BlockPart(rel, st));
            }
            cachedParts = parsed;
        }
        return cachedParts;
    }

    public float getTiltX() {
        return this.entityData.get(DATA_TILT_X);
    }

    public float getTiltZ() {
        return this.entityData.get(DATA_TILT_Z);
    }

    public boolean isSettled() {
        return this.entityData.get(DATA_SETTLED);
    }

    @Override
    public void tick() {
        super.tick();
        this.prevTiltX = getTiltX();
        this.prevTiltZ = getTiltZ();

        if (this.level().isClientSide) {
            return;
        }

        if (isSettled()) {
            // Stays permanently how it fell!
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        // Apply real gravity & air drag
        Vec3 vel = this.getDeltaMovement();
        vel = vel.add(0.0, -0.055, 0.0).scale(0.985);
        this.setDeltaMovement(vel);
        boolean wasOnGround = this.onGround();
        this.move(MoverType.SELF, this.getDeltaMovement());

        // Update rigid-body tilt angle during fall and impact settle
        float tx = getTiltX() + angVelX;
        float tz = getTiltZ() + angVelZ;

        // Clamp realistic resting angle (so blocks never spin endlessly underground)
        float maxAngle = 86.0F;
        tx = Math.max(-maxAngle, Math.min(maxAngle, tx));
        tz = Math.max(-maxAngle, Math.min(maxAngle, tz));

        if (!this.onGround()) {
            airTicks++;
            angVelX *= 0.992F;
            angVelZ *= 0.992F;
        } else {
            // Just struck ground: emit heavy impact dust & sound
            if (!wasOnGround && airTicks > 2) {
                impactEffect();
            }
            // Damp toward natural resting tilt (stays tilted how it fell!)
            if (Math.abs(targetRestTiltX) > 1.0F) {
                angVelX = (targetRestTiltX - tx) * 0.14F + angVelX * 0.65F;
            } else {
                angVelX *= 0.60F;
            }
            if (Math.abs(targetRestTiltZ) > 1.0F) {
                angVelZ = (targetRestTiltZ - tz) * 0.14F + angVelZ * 0.65F;
            } else {
                angVelZ *= 0.60F;
            }
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.45, 0.0, 0.45));
            settleDelay++;
            if (settleDelay > 22 && Math.abs(angVelX) < 0.25F && Math.abs(angVelZ) < 0.25F) {
                this.entityData.set(DATA_SETTLED, true);
                this.setDeltaMovement(Vec3.ZERO);
                angVelX = 0.0F;
                angVelZ = 0.0F;
            }
        }

        this.entityData.set(DATA_TILT_X, tx);
        this.entityData.set(DATA_TILT_Z, tz);

        if (this.getY() < this.level().getMinBuildHeight() - 16) {
            this.discard();
        }
    }

    private void impactEffect() {
        List<BlockPart> parts = getBlockParts();
        BlockState sample = parts.isEmpty() ? Blocks.STONE.defaultBlockState() : parts.get(0).state();
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sample),
                    getX(), getY() + 0.15, getZ(), Math.min(40, 12 + parts.size() * 2), 0.7, 0.18, 0.7, 0.12);
        }
        this.level().playSound(null, blockPosition(), sample.getSoundType().getBreakSound(),
                SoundSource.BLOCKS, 1.0F, 0.72F);
    }

    public void applyBulletDamage(float dmg) {
        this.health -= dmg;
        if (this.health <= 0.0F && !this.level().isClientSide) {
            for (BlockPart p : getBlockParts()) {
                Block.popResource(this.level(), blockPosition().offset(p.relPos()), new ItemStack(p.state().getBlock()));
            }
            impactEffect();
            this.discard();
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide) {
            applyBulletDamage(amount * 5.0F);
        }
        return true;
    }

    @Override
    protected AABB makeBoundingBox() {
        List<BlockPart> parts = getBlockParts();
        if (parts.isEmpty()) {
            return new AABB(getX() - 0.5, getY(), getZ() - 0.5, getX() + 0.5, getY() + 1.0, getZ() + 0.5);
        }
        double minX = 0, maxX = 0, minY = 0, maxY = 1, minZ = 0, maxZ = 0;
        for (BlockPart p : parts) {
            minX = Math.min(minX, p.relPos().getX() - 0.5);
            maxX = Math.max(maxX, p.relPos().getX() + 0.5);
            minY = Math.min(minY, p.relPos().getY());
            maxY = Math.max(maxY, p.relPos().getY() + 1.0);
            minZ = Math.min(minZ, p.relPos().getZ() - 0.5);
            maxZ = Math.max(maxZ, p.relPos().getZ() + 0.5);
        }
        // Keep base bounding compact when tilted so players can navigate around wreckage
        float maxTilt = Math.max(Math.abs(getTiltX()), Math.abs(getTiltZ()));
        double heightScale = Math.max(0.45, Math.cos(Math.toRadians(Math.min(70.0F, maxTilt))));
        return new AABB(
                getX() + minX, getY() + minY, getZ() + minZ,
                getX() + maxX, getY() + minY + (maxY - minY) * heightScale, getZ() + maxZ
        );
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Cluster")) {
            this.entityData.set(DATA_CLUSTER, tag.getCompound("Cluster"));
        }
        this.entityData.set(DATA_TILT_X, tag.getFloat("TiltX"));
        this.entityData.set(DATA_TILT_Z, tag.getFloat("TiltZ"));
        this.entityData.set(DATA_SETTLED, tag.getBoolean("Settled"));
        this.angVelX = tag.getFloat("AngVelX");
        this.angVelZ = tag.getFloat("AngVelZ");
        this.targetRestTiltX = tag.getFloat("RestX");
        this.targetRestTiltZ = tag.getFloat("RestZ");
        this.health = tag.contains("Hp") ? tag.getFloat("Hp") : 100.0F;
        this.prevTiltX = getTiltX();
        this.prevTiltZ = getTiltZ();
        this.refreshDimensions();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Cluster", this.entityData.get(DATA_CLUSTER));
        tag.putFloat("TiltX", getTiltX());
        tag.putFloat("TiltZ", getTiltZ());
        tag.putBoolean("Settled", isSettled());
        tag.putFloat("AngVelX", angVelX);
        tag.putFloat("AngVelZ", angVelZ);
        tag.putFloat("RestX", targetRestTiltX);
        tag.putFloat("RestZ", targetRestTiltZ);
        tag.putFloat("Hp", health);
    }
}
