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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CollapsedStructureEntity extends Entity {
    public static final int MAX_ACTIVE = 24;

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
    private float comHeight = 0.8F;
    private float inertia = 1.0F;
    private float tipDirX = 1.0F;
    private float tipDirZ = 0.0F;
    private int airTicks = 0;
    private int bounceCount = 0;
    private int settleDelay = 0;
    private int ageTicks = 0;
    private float health = 100.0F;

    public CollapsedStructureEntity(EntityType<? extends CollapsedStructureEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public static CollapsedStructureEntity create(Level level, BlockPos anchor, List<BlockPart> parts, float tipDirX, float tipDirZ) {
        if (level instanceof ServerLevel sl) {
            List<CollapsedStructureEntity> existing = sl.getEntitiesOfClass(
                    CollapsedStructureEntity.class, new AABB(anchor).inflate(96.0));
            if (existing.size() >= MAX_ACTIVE) {
                existing.stream().max(Comparator.comparingInt(c -> c.ageTicks)).ifPresent(Entity::discard);
            }
        }

        CollapsedStructureEntity entity = new CollapsedStructureEntity(ModEntities.COLLAPSED_STRUCTURE.get(), level);
        entity.setPos(anchor.getX() + 0.5, anchor.getY() + 0.08, anchor.getZ() + 0.5);

        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        double sumY = 0.0;
        double sumI = 0.0;
        int maxH = 1;
        for (BlockPart p : parts) {
            CompoundTag pt = new CompoundTag();
            pt.putInt("dx", p.relPos().getX());
            pt.putInt("dy", p.relPos().getY());
            pt.putInt("dz", p.relPos().getZ());
            pt.put("state", NbtUtils.writeBlockState(p.state()));
            list.add(pt);
            double py = p.relPos().getY() + 0.5;
            sumY += py;
            sumI += (py * py + p.relPos().getX() * p.relPos().getX() + p.relPos().getZ() * p.relPos().getZ() + 0.35);
            if (p.relPos().getY() + 1 > maxH) maxH = p.relPos().getY() + 1;
        }
        tag.put("Parts", list);
        entity.entityData.set(DATA_CLUSTER, tag);
        entity.cachedParts = new ArrayList<>(parts);
        entity.lastDecodedTag = tag;

        int n = Math.max(1, parts.size());
        entity.comHeight = (float) Math.max(0.45, sumY / n);
        entity.inertia = (float) Math.max(0.9, sumI / n);
        entity.health = Math.max(40.0F, n * 14.0F);

        float len = (float) Math.sqrt(tipDirX * tipDirX + tipDirZ * tipDirZ);
        float dx = len > 0.05F ? tipDirX / len : 1.0F;
        float dz = len > 0.05F ? tipDirZ / len : 0.0F;
        entity.tipDirX = dx;
        entity.tipDirZ = dz;

        // Initial knock impulse from the shattering bullet: starts tipping gently, then gravity whips it over!
        float initialAngularKick = 3.6F / (float) Math.sqrt(entity.inertia);
        entity.angVelX = dz * initialAngularKick;
        entity.angVelZ = -dx * initialAngularKick;

        float restAngle = maxH <= 1
                ? (26.0F + level.random.nextFloat() * 24.0F)
                : Math.min(89.0F, 58.0F + maxH * 10.0F);
        entity.targetRestTiltX = dz * restAngle;
        entity.targetRestTiltZ = -dx * restAngle;

        // Realistic pop & lateral slide impulse
        float popVy = Math.min(0.24F, 0.14F + 0.08F / Math.max(1.0F, n * 0.25F));
        entity.setDeltaMovement(dx * 0.18, popVy, dz * 0.18);
        entity.refreshDimensions();
        return entity;
    }

    /** Lets bullets push and torque fallen/falling rigid rubble blocks! */
    public void applyShotImpulse(Vec3 dir, float strength) {
        if (this.level().isClientSide) return;
        this.entityData.set(DATA_SETTLED, false);
        this.settleDelay = 0;
        this.bounceCount = 0;
        Vec3 n = dir.lengthSqr() > 1e-4 ? dir.normalize() : new Vec3(1, 0, 0);
        float massScale = 1.0F / Math.max(1.0F, (float) Math.sqrt(Math.max(1, getBlockParts().size())));
        this.setDeltaMovement(this.getDeltaMovement().add(n.x * strength * 0.22 * massScale, 0.09 * massScale, n.z * strength * 0.22 * massScale));
        this.angVelX += (float) (n.z * strength * 4.2F * massScale);
        this.angVelZ += (float) (-n.x * strength * 4.2F * massScale);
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

    public float getTiltX() { return this.entityData.get(DATA_TILT_X); }
    public float getTiltZ() { return this.entityData.get(DATA_TILT_Z); }
    public boolean isSettled() { return this.entityData.get(DATA_SETTLED); }

    @Override
    public void tick() {
        super.tick();
        this.prevTiltX = getTiltX();
        this.prevTiltZ = getTiltZ();
        this.ageTicks++;
        if (this.level().isClientSide) return;
        if (isSettled()) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        // True gravity acceleration + air drag
        Vec3 vel = this.getDeltaMovement().add(0.0, -0.068, 0.0).scale(0.985);
        double prevVy = vel.y;
        this.setDeltaMovement(vel);
        boolean wasOnGround = this.onGround();
        this.move(MoverType.SELF, this.getDeltaMovement());

        float tx = getTiltX();
        float tz = getTiltZ();

        // Real gravity topple torque: tau = g * comHeight * sin(theta) / inertia!
        float torqueScale = (2.8F * comHeight) / Math.max(0.9F, inertia);
        angVelX += (float) Math.sin(Math.toRadians(tx)) * torqueScale;
        angVelZ += (float) Math.sin(Math.toRadians(tz)) * torqueScale;

        tx += angVelX;
        tz += angVelZ;

        // Hard ground plane limit so tilted columns bounce off the floor realistically instead of sinking through!
        if (tx > 89.0F)  { tx = 89.0F;  angVelX = -Math.abs(angVelX) * 0.28F; }
        if (tx < -89.0F) { tx = -89.0F; angVelX =  Math.abs(angVelX) * 0.28F; }
        if (tz > 89.0F)  { tz = 89.0F;  angVelZ = -Math.abs(angVelZ) * 0.28F; }
        if (tz < -89.0F) { tz = -89.0F; angVelZ =  Math.abs(angVelZ) * 0.28F; }

        if (!this.onGround()) {
            airTicks++;
            angVelX *= 0.992F;
            angVelZ *= 0.992F;
            // Crush damage to mobs directly underneath falling mass
            if (vel.y < -0.18 && this.level() instanceof ServerLevel sl) {
                for (LivingEntity hit : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.15))) {
                    hit.hurt(this.damageSources().fallingBlock(this), Math.min(18.0F, 3.0F + getBlockParts().size() * 1.4F));
                    hit.push(tipDirX * 0.25, 0.15, tipDirZ * 0.25);
                }
            }
        } else {
            if (!wasOnGround && airTicks > 0 && bounceCount < 2 && prevVy < -0.12) {
                bounceCount++;
                double bounceVy = Math.min(0.16, -prevVy * 0.24);
                this.setDeltaMovement(this.getDeltaMovement().x * 0.60, bounceVy, this.getDeltaMovement().z * 0.60);
                impactEffect();
            } else {
                this.setDeltaMovement(this.getDeltaMovement().multiply(0.55, 0.0, 0.55));
            }
            // Ground friction + gentle settle toward natural resting angle
            angVelX += (targetRestTiltX - tx) * 0.10F;
            angVelZ += (targetRestTiltZ - tz) * 0.10F;
            angVelX *= 0.72F;
            angVelZ *= 0.72F;
            settleDelay++;
            if (settleDelay > 28 && Math.abs(angVelX) < 0.45F && Math.abs(angVelZ) < 0.45F
                    && Math.abs(this.getDeltaMovement().x) < 0.01 && Math.abs(this.getDeltaMovement().z) < 0.01) {
                this.entityData.set(DATA_SETTLED, true);
                this.setDeltaMovement(Vec3.ZERO);
            }
        }

        this.entityData.set(DATA_TILT_X, tx);
        this.entityData.set(DATA_TILT_Z, tz);
        if (this.getY() < this.level().getMinBuildHeight() - 16) this.discard();
    }

    private void impactEffect() {
        List<BlockPart> parts = getBlockParts();
        BlockState sample = parts.isEmpty() ? Blocks.STONE.defaultBlockState() : parts.get(0).state();
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sample),
                    getX(), getY() + 0.22, getZ(), Math.min(44, 14 + parts.size() * 3), 0.85, 0.22, 0.85, 0.14);
        }
        this.level().playSound(null, blockPosition(), sample.getSoundType().getBreakSound(),
                SoundSource.BLOCKS, 1.0F, 0.66F);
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

    @Override public boolean isPickable() { return true; }
    @Override public boolean canBeCollidedWith() { return true; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide) {
            if (source != null && source.getEntity() != null) {
                applyShotImpulse(this.position().subtract(source.getEntity().position()), 1.0F);
            }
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
        return new AABB(getX() + minX, getY() + minY, getZ() + minZ,
                getX() + maxX, getY() + maxY * 0.72, getZ() + maxZ);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Cluster")) this.entityData.set(DATA_CLUSTER, tag.getCompound("Cluster"));
        this.entityData.set(DATA_TILT_X, tag.getFloat("TiltX"));
        this.entityData.set(DATA_TILT_Z, tag.getFloat("TiltZ"));
        this.entityData.set(DATA_SETTLED, tag.getBoolean("Settled"));
        this.angVelX = tag.getFloat("AngVelX");
        this.angVelZ = tag.getFloat("AngVelZ");
        this.targetRestTiltX = tag.getFloat("RestX");
        this.targetRestTiltZ = tag.getFloat("RestZ");
        this.comHeight = tag.contains("ComH") ? tag.getFloat("ComH") : 0.8F;
        this.inertia = tag.contains("Inertia") ? tag.getFloat("Inertia") : 1.0F;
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
        tag.putFloat("ComH", comHeight);
        tag.putFloat("Inertia", inertia);
        tag.putFloat("Hp", health);
    }
}
