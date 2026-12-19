package com.realballistics.physics;

import com.realballistics.network.NetworkHandler;
import com.realballistics.network.SyncBlockDentPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class BlockDentManager {
    private static final int MAX_CLUSTER_BLOCKS = 96;
    private static final int COLLAPSE_THRESHOLD = 40; // falls when <= 40% integrity remains!

    private static final Map<BlockPos, BlockDentData> SERVER_DENTS = new ConcurrentHashMap<>();
    private static final Map<BlockPos, BlockDentData> CLIENT_DENTS = new ConcurrentHashMap<>();

    private BlockDentManager() {}

    public static Map<BlockPos, BlockDentData> getClientDents() {
        return CLIENT_DENTS;
    }

    public static void putClientDent(BlockPos pos, BlockDentData data) {
        if (data == null || data.integrity <= 0 || data.craters.isEmpty()) {
            CLIENT_DENTS.remove(pos);
        } else {
            CLIENT_DENTS.put(pos.immutable(), data);
        }
    }

    public static void applyBulletDent(ServerLevel level, BlockPos pos, Direction face,
                                       Vec3 hitLoc, Vec3 bulletDir, int rawDent) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0f) {
            return; // Ignore bedrock / unbreakable blocks
        }
        float hardness = Math.max(0.35f, state.getDestroySpeed(level, pos));
        // Softer blocks dent faster; obsidian resists strongly
        int effectiveDent = Math.max(4, Math.round(rawDent / (0.6f + hardness * 0.45f)));

        BlockDentData data = SERVER_DENTS.computeIfAbsent(pos.immutable(), k -> new BlockDentData());
        data.integrity = Math.max(0, data.integrity - effectiveDent);

        // Compute face-local UV for accurate crater placement
        double lx = hitLoc.x - pos.getX();
        double ly = hitLoc.y - pos.getY();
        double lz = hitLoc.z - pos.getZ();
        float u, v;
        switch (face) {
            case NORTH, SOUTH -> { u = (float) lx; v = (float) ly; }
            case EAST, WEST -> { u = (float) lz; v = (float) ly; }
            default -> { u = (float) lx; v = (float) lz; }
        }
        float craterScale = 0.16f + (1.0f - data.integrity / 100.0f) * 0.14f;
        data.addCrater(face, u, v, craterScale);

        // Impact debris particles & block sound
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                hitLoc.x + face.getStepX() * 0.05,
                hitLoc.y + face.getStepY() * 0.05,
                hitLoc.z + face.getStepZ() * 0.05,
                8, 0.12, 0.12, 0.12, 0.08);
        level.playSound(null, pos, state.getSoundType().getHitSound(), SoundSource.BLOCKS, 0.8f, 0.9f);

        if (data.integrity <= COLLAPSE_THRESHOLD) {
            // Structural failure! Trigger rigid-body collapse of this block + everything supported on top of it!
            SERVER_DENTS.remove(pos);
            syncDentToNearby(level, pos, null);
            triggerStructuralCollapse(level, pos, bulletDir);
        } else {
            syncDentToNearby(level, pos, data);
        }
    }

    private static void triggerStructuralCollapse(ServerLevel level, BlockPos origin, Vec3 bulletDir) {
        BlockState originState = level.getBlockState(origin);
        if (originState.isAir()) return;

        // Collect origin + connected blocks above it (and overhanging neighbors resting on the broken column)
        Set<BlockPos> cluster = new LinkedHashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        cluster.add(origin.immutable());
        queue.add(origin.immutable());

        // Add direct upper/side structural load that depends on this block
        while (!queue.isEmpty() && cluster.size() < MAX_CLUSTER_BLOCKS) {
            BlockPos current = queue.poll();
            // Always propagate straight UP so entire columns/walls resting on top fall as one whole!
            BlockPos up = current.above();
            if (isCollapsible(level, up) && !cluster.contains(up)) {
                cluster.add(up);
                queue.add(up);
            }
            // Propagate horizontally ONLY for elevated blocks (>= origin.y + 1) to pull connected roofs/lintels!
            if (current.getY() > origin.getY()) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos side = current.relative(dir);
                    if (!cluster.contains(side) && isCollapsible(level, side)) {
                        // Include side block if it has no solid foundation directly beneath it
                        // (or is directly part of the upper tier right above origin)
                        BlockPos belowSide = side.below();
                        boolean ungrounded = level.getBlockState(belowSide).isAir()
                                || cluster.contains(belowSide);
                        if (ungrounded || side.distManhattan(origin) <= 2) {
                            cluster.add(side);
                            queue.add(side);
                        }
                    }
                }
            }
        }

        // Compute center of mass
        double sumX = 0, sumY = 0, sumZ = 0;
        for (BlockPos p : cluster) {
            sumX += p.getX() + 0.5;
            sumY += p.getY() + 0.5;
            sumZ += p.getZ() + 0.5;
        }
        int cx = (int) Math.floor(sumX / cluster.size());
        int cy = (int) Math.floor(sumY / cluster.size());
        int cz = (int) Math.floor(sumZ / cluster.size());
        BlockPos pivot = new BlockPos(cx, cy, cz);

        List<StructureBlockEntry> entries = new ArrayList<>(cluster.size());
        for (BlockPos p : cluster) {
            BlockState st = level.getBlockState(p);
            if (!st.isAir()) {
                entries.add(new StructureBlockEntry(p.subtract(pivot), st));
            }
        }

        // Clear world blocks cleanly (without spawning vanilla drops) & clear any stale dents
        for (BlockPos p : cluster) {
            SERVER_DENTS.remove(p);
            syncDentToNearby(level, p, null);
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }

        Vec3 center = new Vec3(cx + 0.5, cy + 0.5, cz + 0.5);
        FallingStructureEntity falling = FallingStructureEntity.create(level, center, entries, bulletDir);
        level.addFreshEntity(falling);

        // Collapse dust & crunch
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, originState),
                origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5,
                28, 0.45, 0.45, 0.45, 0.14);
        level.playSound(null, origin, originState.getSoundType().getBreakSound(),
                SoundSource.BLOCKS, 1.35f, 0.65f);
    }

    private static boolean isCollapsible(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (st.isAir() || st.liquid()) return false;
        if (st.getDestroySpeed(level, pos) < 0.0f) return false;
        if (st.hasBlockEntity()) return false; // Protect chests/furnaces from disappearing
        return true;
    }

    private static void syncDentToNearby(ServerLevel level, BlockPos pos, BlockDentData data) {
        NetworkHandler.CHANNEL.send(
                PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)),
                new SyncBlockDentPacket(pos, data)
        );
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            CLIENT_DENTS.clear();
        } else {
            SERVER_DENTS.clear();
        }
    }
}
