package com.portalgun.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Immutable descriptor of an active portal mounted on a wall, floor, or ceiling. */
public final class PortalData {
    public static final double WIDTH = 1.0;
    public static final double HEIGHT = 2.0;

    private final UUID id;
    private final UUID ownerId;
    private final PortalColor color;
    private final Direction face;
    private final Direction upDir;
    private final Vec3 center;
    private final List<BlockPos> backingBlocks;
    private final long createdGameTime;
    private final PortalMath.Frame frame;
    private final AABB detectionBox;

    public PortalData(UUID id, UUID ownerId, PortalColor color, Direction face, Direction upDir,
                      Vec3 center, List<BlockPos> backingBlocks, long createdGameTime) {
        this.id = id;
        this.ownerId = ownerId;
        this.color = color;
        this.face = face;
        this.upDir = upDir;
        this.center = center;
        this.backingBlocks = Collections.unmodifiableList(new ArrayList<>(backingBlocks));
        this.createdGameTime = createdGameTime;
        this.frame = PortalMath.Frame.of(
            new Vector3d(center.x, center.y, center.z),
            new Vector3d(face.getStepX(), face.getStepY(), face.getStepZ()),
            new Vector3d(upDir.getStepX(), upDir.getStepY(), upDir.getStepZ()),
            WIDTH,
            HEIGHT
        );
        this.detectionBox = new AABB(
            center.x - 1.6, center.y - 1.6, center.z - 1.6,
            center.x + 1.6, center.y + 1.6, center.z + 1.6
        );
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public PortalColor getColor() { return color; }
    public Direction getFace() { return face; }
    public Direction getUpDir() { return upDir; }
    public Vec3 getCenter() { return center; }
    public List<BlockPos> getBackingBlocks() { return backingBlocks; }
    public long getCreatedGameTime() { return createdGameTime; }
    public PortalMath.Frame getFrame() { return frame; }
    public AABB getDetectionBox() { return detectionBox; }

    public Vec3 getNormalVec() {
        return new Vec3(frame.normal().x, frame.normal().y, frame.normal().z);
    }

    public boolean isBackingBlock(BlockPos pos) {
        for (BlockPos b : backingBlocks) {
            if (b.equals(pos)) return true;
        }
        return false;
    }

    public boolean sharesBackingBlock(PortalData other) {
        if (this.face != other.face) return false;
        for (BlockPos a : this.backingBlocks) {
            for (BlockPos b : other.backingBlocks) {
                if (a.equals(b)) return true;
            }
        }
        return false;
    }

    /** Smooth opening expansion factor in [0, 1] over the first 6 ticks. */
    public float getOpenScale(long currentGameTime, float partialTick) {
        float age = (currentGameTime - createdGameTime) + partialTick;
        if (age <= 0.0f) return 0.05f;
        if (age >= 6.0f) return 1.0f;
        float t = age / 6.0f;
        // Slight crisp overshoot-free easeOutBack-like pop
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putUUID("Owner", ownerId);
        tag.putInt("Color", color.id);
        tag.putInt("Face", face.get3DDataValue());
        tag.putInt("Up", upDir.get3DDataValue());
        tag.putDouble("Cx", center.x);
        tag.putDouble("Cy", center.y);
        tag.putDouble("Cz", center.z);
        tag.putLong("Created", createdGameTime);
        ListTag list = new ListTag();
        for (BlockPos p : backingBlocks) {
            list.add(NbtUtils.writeBlockPos(p));
        }
        tag.put("Backing", list);
        return tag;
    }

    public static PortalData load(CompoundTag tag) {
        UUID id = tag.getUUID("Id");
        UUID owner = tag.getUUID("Owner");
        PortalColor color = PortalColor.byId(tag.getInt("Color"));
        Direction face = Direction.from3DDataValue(tag.getInt("Face"));
        Direction up = Direction.from3DDataValue(tag.getInt("Up"));
        Vec3 center = new Vec3(tag.getDouble("Cx"), tag.getDouble("Cy"), tag.getDouble("Cz"));
        long created = tag.getLong("Created");
        List<BlockPos> backing = new ArrayList<>();
        ListTag list = tag.getList("Backing", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            backing.add(NbtUtils.readBlockPos(list.getCompound(i)));
        }
        return new PortalData(id, owner, color, face, up, center, backing, created);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeUUID(ownerId);
        buf.writeByte(color.id);
        buf.writeByte(face.get3DDataValue());
        buf.writeByte(upDir.get3DDataValue());
        buf.writeDouble(center.x);
        buf.writeDouble(center.y);
        buf.writeDouble(center.z);
        buf.writeVarLong(createdGameTime);
        buf.writeVarInt(backingBlocks.size());
        for (BlockPos p : backingBlocks) {
            buf.writeBlockPos(p);
        }
    }

    public static PortalData fromBytes(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        UUID owner = buf.readUUID();
        PortalColor color = PortalColor.byId(buf.readByte());
        Direction face = Direction.from3DDataValue(buf.readByte());
        Direction up = Direction.from3DDataValue(buf.readByte());
        Vec3 center = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        long created = buf.readVarLong();
        int n = buf.readVarInt();
        List<BlockPos> backing = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            backing.add(buf.readBlockPos());
        }
        return new PortalData(id, owner, color, face, up, center, backing, created);
    }
}
