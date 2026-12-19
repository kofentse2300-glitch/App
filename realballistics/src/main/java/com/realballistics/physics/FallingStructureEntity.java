package com.realballistics.physics;

import com.realballistics.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * A whole multi-block assembly that falls together under rigid-body gravity and angular tipping
 * when a supporting block drops to <= 40% integrity.
 */
public class FallingStructureEntity extends Entity implements IEntityAdditionalSpawnData {
    public final List<StructureBlockEntry> blocks = new ArrayList<>();

    public float rotPitch = 0.0f;
    public float rotRoll = 0.0f;
    public float rotYaw = 0.0f;
    public float prevRotPitch = 0.0f;
    public float prevRotRoll = 0.0f;
    public float prevRotYaw = 0.0f;

    public float angVelPitch = 0.0f;
    public float angVelRoll = 0.0f;
    public float angVelYaw = 0.0f;

    public float minRelX = -0.5f, minRelY = -0.5f, minRelZ = -0.5f;
    public float maxRelX = 0.5f, maxRelY = 0.5f, maxRelZ = 0.5f;

    private int settleTicks = 0;
    private int bounceCount = 0;

    public FallingStructureEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public static FallingStructureEntity create(ServerLevel level, Vec3 center,
                                                List<StructureBlockEntry> entries, Vec3 bulletDir) {
        FallingStructureEntity entity = new FallingStructureEntity(ModEntities.FALLING_STRUCTURE.get(), level);
        entity.setPos(center.x, center.y, center.z);
        entity.blocks.addAll(entries);
        entity.recomputeLocalBounds();

        // Kick slightly away from the bullet impact side with realistic tipping torque!
        Vec3 push = bulletDir.normalize();
        entity.setDeltaMovement(push.x * 0.07, -0.02, push.z * 0.07);
        entity.angVelPitch = (float) (push.z * (1.8 + level.random.nextFloat() * 1.6));
        entity.angVelRoll = (float) (-push.x * (1.8 + level.random.nextFloat() * 1.6));
        entity.angVelYaw = (float) ((level.random.nextFloat() - 0.5) * 0.9);
        // Tiny initial crack tilt for immediate dramatic breakaway
        entity.rotPitch = entity.angVelPitch * 0.35f;
        entity.rotRoll = entity.angVelRoll * 0.35f;
        return entity;
    }

    public void recomputeLocalBounds() {
        if (blocks.isEmpty()) return;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (StructureBlockEntry e : blocks) {
            minX = Math.min(minX, e.relPos().getX());
            minY = Math.min(minY, e.relPos().getY());
            minZ = Math.min(minZ, e.relPos().getZ());
            maxX = Math.max(maxX, e.relPos().getX());
            maxY = Math.max(maxY, e.relPos().getY());
            maxZ = Math.max(maxZ, e.relPos().getZ());
        }
        minRelX = minX - 0.5f;
        minRelY = minY - 0.5f;
        minRelZ = minZ - 0.5f;
        maxRelX = maxX + 0.5f;
        maxRelY = maxY + 0.5f;
        maxRelZ = maxZ + 0.5f;
        refreshBoundingBox();
    }

    private void refreshBoundingBox() {
        double halfX = Math.max(0.5, (maxRelX - minRelX) * 0.5);
        double halfY = Math.max(0.5, (maxRelY - minRelY) * 0.5);
        double halfZ = Math.max(0.5, (maxRelZ - minRelZ) * 0.5);
        double r = Math.max(0.5, Math.min(halfX, Math.max(halfY * 0.55, halfZ)));
        setBoundingBox(new AABB(
                getX() - r, getY() - Math.min(halfY, 1.2), getZ() - r,
                getX() + r, getY() + Math.min(halfY, 1.2), getZ() + r
        ));
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void tick() {
        super.tick();
        prevRotPitch = rotPitch;
        prevRotRoll = rotRoll;
        prevRotYaw = rotYaw;

        Vec3 vel = getDeltaMovement();
        // Gravity + light air drag
        vel = vel.add(0, -0.055, 0).scale(0.985);

        double nextX = getX() + vel.x;
        double nextY = getY() + vel.y;
        double nextZ = getZ() + vel.z;

        // Calculate lowest corner height considering current tilt
        double halfH = Math.max(0.5, (maxRelY - minRelY) * 0.5);
        double halfW = Math.max(0.5, Math.max(maxRelX - minRelX, maxRelZ - minRelZ) * 0.5);
        float tiltMag = (float) Math.hypot(Math.sin(Math.toRadians(rotPitch)), Math.sin(Math.toRadians(rotRoll)));
        double effectiveBottomOffset = Math.max(0.5, Mth.lerp(Math.min(1.0, tiltMag), halfH, Math.max(0.5, halfW * 0.72)));

        BlockPos checkPos = BlockPos.containing(nextX, nextY - effectiveBottomOffset - 0.08, nextZ);
        boolean hitGround = !level().getBlockState(checkPos).isAir()
                && level().getBlockState(checkPos).isSolid();

        if (hitGround && vel.y < 0.0) {
            if (bounceCount == 0 && Math.abs(vel.y) > 0.16 && !level().isClientSide) {
                // Impact dust + heavy thud!
                ServerLevel sLevel = (ServerLevel) level();
                if (!blocks.isEmpty()) {
                    sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, blocks.get(0).state()),
                            getX(), checkPos.getY() + 1.05, getZ(), 22, halfW * 0.6, 0.25, halfW * 0.6, 0.12);
                }
                sLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.55f, 0.62f);
                sLevel.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.2f, 0.7f);
            }

            if (bounceCount < 2 && Math.abs(vel.y) > 0.14) {
                bounceCount++;
                vel = new Vec3(vel.x * 0.55, -vel.y * 0.22, vel.z * 0.55);
                angVelPitch *= 0.62f;
                angVelRoll *= 0.62f;
                angVelYaw *= 0.5f;
                // Natural topple on ground hit toward existing tilt direction
                if (Math.abs(rotPitch) > 4.0f) angVelPitch += Math.signum(rotPitch) * 1.4f;
                if (Math.abs(rotRoll) > 4.0f) angVelRoll += Math.signum(rotRoll) * 1.4f;
            } else {
                vel = new Vec3(vel.x * 0.35, 0.0, vel.z * 0.35);
                angVelPitch *= 0.72f;
                angVelRoll *= 0.72f;
                angVelYaw *= 0.70f;
                settleTicks++;
            }
            nextY = checkPos.getY() + 1.0 + effectiveBottomOffset;
        }

        // Clamp max tilt so structures come to rest naturally on their side (~0..88 deg)
        rotPitch = Mth.clamp(rotPitch + angVelPitch, -88.0f, 88.0f);
        rotRoll = Mth.clamp(rotRoll + angVelRoll, -88.0f, 88.0f);
        rotYaw = (rotYaw + angVelYaw) % 360.0f;
        angVelPitch *= 0.96f;
        angVelRoll *= 0.96f;
        angVelYaw *= 0.95f;

        setDeltaMovement(vel);
        setPos(nextX, nextY, nextZ);
        refreshBoundingBox();

        // Settle permanently into SettledDebrisEntity — stays EXACTLY how it fell!
        if (!level().isClientSide && (settleTicks >= 16 || tickCount > 160)) {
            SettledDebrisEntity settled = SettledDebrisEntity.fromFalling((ServerLevel) level(), this);
            level().addFreshEntity(settled);
            discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        blocks.clear();
        ListTag list = tag.getList("Blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            blocks.add(StructureBlockEntry.readNbt(list.getCompound(i), level()));
        }
        rotPitch = tag.getFloat("RotPitch");
        rotRoll = tag.getFloat("RotRoll");
        rotYaw = tag.getFloat("RotYaw");
        angVelPitch = tag.getFloat("AVP");
        angVelRoll = tag.getFloat("AVR");
        angVelYaw = tag.getFloat("AVY");
        recomputeLocalBounds();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ListTag list = new ListTag();
        for (StructureBlockEntry e : blocks) {
            list.add(e.writeNbt());
        }
        tag.put("Blocks", list);
        tag.putFloat("RotPitch", rotPitch);
        tag.putFloat("RotRoll", rotRoll);
        tag.putFloat("RotYaw", rotYaw);
        tag.putFloat("AVP", angVelPitch);
        tag.putFloat("AVR", angVelRoll);
        tag.putFloat("AVY", angVelYaw);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeFloat(rotPitch);
        buf.writeFloat(rotRoll);
        buf.writeFloat(rotYaw);
        buf.writeFloat(angVelPitch);
        buf.writeFloat(angVelRoll);
        buf.writeFloat(angVelYaw);
        buf.writeVarInt(blocks.size());
        for (StructureBlockEntry e : blocks) {
            buf.writeNbt(e.writeNbt());
        }
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        rotPitch = prevRotPitch = buf.readFloat();
        rotRoll = prevRotRoll = buf.readFloat();
        rotYaw = prevRotYaw = buf.readFloat();
        angVelPitch = buf.readFloat();
        angVelRoll = buf.readFloat();
        angVelYaw = buf.readFloat();
        blocks.clear();
        int count = buf.readVarInt();
        for (int i = 0; i < count; i++) {
            CompoundTag nbt = buf.readNbt();
            if (nbt != null) blocks.add(StructureBlockEntry.readNbt(nbt, level()));
        }
        recomputeLocalBounds();
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0 * 128.0;
    }
}
