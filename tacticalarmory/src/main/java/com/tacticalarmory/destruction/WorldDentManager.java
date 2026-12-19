package com.tacticalarmory.destruction;

import com.tacticalarmory.network.ModNetwork;
import com.tacticalarmory.network.SyncBlockDentPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorldDentManager extends SavedData {
    private static final String DATA_NAME = "tacticalarmory_dents";
    private static final int MAX_CLUSTER_BLOCKS = 48;

    private final Map<BlockPos, BlockDentRecord> dents = new HashMap<>();

    public static WorldDentManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(WorldDentManager::load, WorldDentManager::new, DATA_NAME);
    }

    public static WorldDentManager load(CompoundTag tag) {
        WorldDentManager mgr = new WorldDentManager();
        ListTag list = tag.getList("Dents", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            BlockPos pos = BlockPos.of(entry.getLong("P"));
            BlockDentRecord rec = BlockDentRecord.load(entry.getCompound("D"));
            mgr.dents.put(pos, rec);
        }
        return mgr;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<BlockPos, BlockDentRecord> e : dents.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("P", e.getKey().asLong());
            entry.put("D", e.getValue().save());
            list.add(entry);
        }
        tag.put("Dents", list);
        return tag;
    }

    public BlockDentRecord getRecord(BlockPos pos) {
        return dents.get(pos);
    }

    public void applyBulletImpact(ServerLevel level, BlockPos pos, Vec3 hitPos, Direction face, Vec3 shotDir, float dentPower) {
        BlockState state = level.getBlockState(pos);
        if (!level.isLoaded(pos) || state.isAir() || state.liquid()) return;

        float hardness = state.getDestroySpeed(level, pos);
        float delta = DentMath.computeDentDelta(dentPower, hardness);
        if (delta <= 0.0F) return;

        BlockDentRecord rec = dents.computeIfAbsent(pos.immutable(), k -> new BlockDentRecord());
        rec.remaining = DentMath.applyDent(rec.remaining, delta);

        // Compute face-local UV for precise crater decal placement
        float lx = (float) (hitPos.x - pos.getX());
        float ly = (float) (hitPos.y - pos.getY());
        float lz = (float) (hitPos.z - pos.getZ());
        float u;
        float v;
        switch (face) {
            case NORTH, SOUTH -> { u = lx; v = ly; }
            case EAST, WEST -> { u = lz; v = ly; }
            default -> { u = lx; v = lz; }
        }
        u = Math.max(0.12F, Math.min(0.88F, u));
        v = Math.max(0.12F, Math.min(0.88F, v));
        rec.addCrater(u, v, face.ordinal(), DentMath.craterScale(rec.remaining), (float) shotDir.x, (float) shotDir.z);

        // Chip particles & metallic/stone ricochet sound
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                hitPos.x, hitPos.y, hitPos.z, 10, 0.08, 0.08, 0.08, 0.14);
        level.playSound(null, pos, state.getSoundType().getHitSound(), SoundSource.BLOCKS, 0.85F, 1.15F);

        if (DentMath.shouldCollapse(rec.remaining)) {
            triggerStructuralCollapse(level, pos, rec.tipDirX, rec.tipDirZ);
        } else {
            this.setDirty();
            ModNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)),
                    new SyncBlockDentPacket(pos, rec.save(), false)
            );
        }
    }

    public CollapsedStructureEntity triggerStructuralCollapse(ServerLevel level, BlockPos anchor, float tipDirX, float tipDirZ) {
        StructuralCollapseScanner.GridPos start = new StructuralCollapseScanner.GridPos(anchor.getX(), anchor.getY(), anchor.getZ());
        List<StructuralCollapseScanner.GridPos> cluster = StructuralCollapseScanner.collectSupportedCluster(
                start, MAX_CLUSTER_BLOCKS, gp -> {
                    BlockPos bp = new BlockPos(gp.x(), gp.y(), gp.z());
                    BlockState st = level.getBlockState(bp);
                    return !st.isAir() && !st.liquid() && st.getDestroySpeed(level, bp) >= 0.0F;
                });

        if (cluster.isEmpty()) return null;

        List<CollapsedStructureEntity.BlockPart> parts = new ArrayList<>();
        for (StructuralCollapseScanner.GridPos gp : cluster) {
            BlockPos bp = new BlockPos(gp.x(), gp.y(), gp.z());
            BlockState st = level.getBlockState(bp);
            parts.add(new CollapsedStructureEntity.BlockPart(bp.subtract(anchor), st));
            dents.remove(bp);
            ModNetwork.CHANNEL.send(
                    PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(bp)),
                    new SyncBlockDentPacket(bp, new CompoundTag(), true)
            );
            // Clear block cleanly with zero item spam (becomes part of the solid falling cluster!)
            level.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
        }

        this.setDirty();
        CollapsedStructureEntity entity = CollapsedStructureEntity.create(level, anchor, parts, tipDirX, tipDirZ);
        level.addFreshEntity(entity);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, parts.get(0).state()),
                anchor.getX() + 0.5, anchor.getY() + 0.5, anchor.getZ() + 0.5, 22, 0.45, 0.45, 0.45, 0.16);
        return entity;
    }
}
