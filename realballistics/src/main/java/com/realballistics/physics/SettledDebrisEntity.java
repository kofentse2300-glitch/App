package com.realballistics.physics;

import com.realballistics.registry.ModEntities;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent fallen structure that stays resting at the exact angle and position it fell.
 * Players can walk on it and shoot it apart into individual block drops.
 */
public class SettledDebrisEntity extends Entity implements IEntityAdditionalSpawnData {
    public final List<StructureBlockEntry> blocks = new ArrayList<>();
    public float rotPitch = 0.0f;
    public float rotRoll = 0.0f;
    public float rotYaw = 0.0f;
    public int integrity = 100;

    public float minRelX = -0.5f, minRelY = -0.5f, minRelZ = -0.5f;
    public float maxRelX = 0.5f, maxRelY = 0.5f, maxRelZ = 0.5f;

    public SettledDebrisEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public static SettledDebrisEntity fromFalling(ServerLevel level, FallingStructureEntity falling) {
        SettledDebrisEntity settled = new SettledDebrisEntity(ModEntities.SETTLED_DEBRIS.get(), level);
        settled.setPos(falling.getX(), falling.getY(), falling.getZ());
        settled.blocks.addAll(falling.blocks);
        settled.rotPitch = falling.rotPitch;
        settled.rotRoll = falling.rotRoll;
        settled.rotYaw = falling.rotYaw;
        settled.integrity = Math.max(40, Math.min(200, falling.blocks.size() * 25));
        settled.recomputeBounds();
        return settled;
    }

    public void recomputeBounds() {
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

        double halfX = Math.max(0.5, (maxRelX - minRelX) * 0.45);
        double halfY = Math.max(0.45, Math.min(1.6, (maxRelY - minRelY) * 0.45));
        double halfZ = Math.max(0.5, (maxRelZ - minRelZ) * 0.45);
        setBoundingBox(new AABB(
                getX() - halfX, getY() - halfY, getZ() - halfZ,
                getX() + halfX, getY() + halfY, getZ() + halfZ
        ));
    }

    public void applyBulletDamage(int amount, ServerLevel level) {
        integrity -= amount;
        if (!blocks.isEmpty()) {
            StructureBlockEntry sample = blocks.get(level.random.nextInt(blocks.size()));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sample.state()),
                    getX(), getY() + 0.25, getZ(), 10, 0.4, 0.25, 0.4, 0.08);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.8f, 0.85f);
        }
        if (integrity <= 0) {
            for (StructureBlockEntry e : blocks) {
                ItemStack drop = new ItemStack(e.state().getBlock());
                if (!drop.isEmpty()) {
                    ItemEntity item = new ItemEntity(level,
                            getX() + (level.random.nextDouble() - 0.5) * 0.8,
                            getY() + 0.2,
                            getZ() + (level.random.nextDouble() - 0.5) * 0.8,
                            drop);
                    level.addFreshEntity(item);
                }
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0f, 0.7f);
            discard();
        }
    }

    @Override
    protected void defineSynchedData() {}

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
        integrity = tag.getInt("Integrity");
        recomputeBounds();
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
        tag.putInt("Integrity", integrity);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeFloat(rotPitch);
        buf.writeFloat(rotRoll);
        buf.writeFloat(rotYaw);
        buf.writeVarInt(blocks.size());
        for (StructureBlockEntry e : blocks) {
            buf.writeNbt(e.writeNbt());
        }
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        rotPitch = buf.readFloat();
        rotRoll = buf.readFloat();
        rotYaw = buf.readFloat();
        blocks.clear();
        int count = buf.readVarInt();
        for (int i = 0; i < count; i++) {
            CompoundTag nbt = buf.readNbt();
            if (nbt != null) blocks.add(StructureBlockEntry.readNbt(nbt, level()));
        }
        recomputeBounds();
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0 * 128.0;
    }
}
