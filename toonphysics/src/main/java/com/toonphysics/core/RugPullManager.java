package com.toonphysics.core;

import com.toonphysics.ToonConfig;
import com.toonphysics.entity.RugPullBlockEntity;
import com.toonphysics.registry.ModEntities;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Orchestrates rippling cartoon terrain rug pulls that roll upward and collapse
 * dynamically row-by-row, tossing entities into midair coyote-time before they fall.
 */
public final class RugPullManager {
    private static final List<ActiveWave> ACTIVE_WAVES = new ArrayList<>();

    private static class ActiveWave {
        final ServerLevel level;
        final UUID casterId;
        final BlockPos origin;
        final Direction forward;
        final Direction right;
        final int halfWidth;
        final int length;
        final int depth;
        final Map<BlockPos, BlockState> savedBlocks = new LinkedHashMap<>();
        int currentRow = 0;
        int tickDelay = 0;
        int removedCount = 0;

        ActiveWave(ServerLevel level, UUID casterId, BlockPos origin, Direction forward,
                   int width, int length, int depth) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            this.forward = forward;
            this.right = forward.getClockWise();
            this.halfWidth = Math.max(0, (width - 1) / 2);
            this.length = length;
            this.depth = depth;
        }
    }

    private RugPullManager() {}

    public static void clearAll() {
        ACTIVE_WAVES.clear();
    }

    public static boolean startRugPull(ServerLevel level, LivingEntity caster, BlockPos startFloor, Direction forward) {
        if (!forward.getAxis().isHorizontal()) {
            forward = Direction.NORTH;
        }
        int width = ToonConfig.RUG_PULL_WIDTH.get();
        int length = ToonConfig.RUG_PULL_LENGTH.get();
        int depth = ToonConfig.RUG_PULL_DEPTH.get();
        ActiveWave wave = new ActiveWave(level, caster == null ? null : caster.getUUID(),
                startFloor, forward, width, length, depth);
        ACTIVE_WAVES.add(wave);

        level.playSound(null, startFloor.getX() + 0.5, startFloor.getY() + 1.0, startFloor.getZ() + 0.5,
                ModSounds.RUG_PULL.get(), SoundSource.BLOCKS, 1.15F, 0.95F);
        level.sendParticles(ModParticles.TOON_DUST.get(),
                startFloor.getX() + 0.5, startFloor.getY() + 1.1, startFloor.getZ() + 0.5,
                10, 0.8, 0.2, 0.8, 0.08);
        return true;
    }

    public static int tickWaves(ServerLevel level) {
        int totalPulledThisTick = 0;
        Iterator<ActiveWave> it = ACTIVE_WAVES.iterator();
        while (it.hasNext()) {
            ActiveWave w = it.next();
            if (w.level != level) continue;
            if (w.tickDelay > 0) {
                w.tickDelay--;
                continue;
            }
            if (w.currentRow < w.length) {
                totalPulledThisTick += pullRow(w, w.currentRow);
                w.currentRow++;
                w.tickDelay = 1; // crisp rippling wave every 2 ticks
            } else {
                if (!w.savedBlocks.isEmpty()) {
                    ToonStudioSavedData data = ToonStudioSavedData.get(level.getServer());
                    data.pushRugSnapshot(new ToonStudioSavedData.RugSnapshot(
                            level.dimension().location().toString(),
                            w.savedBlocks,
                            ToonConfig.RUG_PULL_AUTO_RESTORE_TICKS.get()
                    ));
                }
                it.remove();
            }
        }

        // Handle optional timed auto-restore
        ToonStudioSavedData data = ToonStudioSavedData.get(level.getServer());
        Iterator<ToonStudioSavedData.RugSnapshot> sit = data.rugUndoStack.iterator();
        String dimKey = level.dimension().location().toString();
        while (sit.hasNext()) {
            ToonStudioSavedData.RugSnapshot snap = sit.next();
            if (snap.dimension.equals(dimKey) && snap.autoRestoreTicksLeft > 0) {
                snap.autoRestoreTicksLeft--;
                if (snap.autoRestoreTicksLeft == 0) {
                    applyRestore(level, snap);
                    sit.remove();
                }
            }
        }
        return totalPulledThisTick;
    }

    private static int pullRow(ActiveWave w, int row) {
        int pulled = 0;
        Vec3 pullDir = Vec3.atLowerCornerOf(w.forward.getOpposite().getNormal());
        BlockPos rowCenter = w.origin.relative(w.forward, row);

        // Trip entities standing on this row right before the floor vanishes!
        double ex = w.forward.getAxis() == Direction.Axis.Z ? (w.halfWidth + 0.6) : 0.9;
        double ez = w.forward.getAxis() == Direction.Axis.X ? (w.halfWidth + 0.6) : 0.9;
        AABB strip = new AABB(rowCenter).inflate(ex, 1.8, ez);
        for (Entity e : w.level.getEntitiesOfClass(Entity.class, strip,
                ent -> ent.isAlive() && !(ent instanceof RugPullBlockEntity))) {
            boolean isCaster = w.casterId != null && w.casterId.equals(e.getUUID());
            if (isCaster && row == 0) {
                // Give caster a cheeky backward tug hop
                e.setDeltaMovement(pullDir.scale(0.32).add(0, 0.28, 0));
                e.hurtMarked = true;
            } else {
                // Flip & pop victims up into coyote-time hang!
                e.setDeltaMovement(pullDir.scale(0.22).add(0, 0.44, 0));
                e.hurtMarked = true;
                if (e instanceof LivingEntity living) {
                    EntityCartoonState st = CartoonPhysicsManager.getState(living);
                    st.coyoteTicksLeft = Math.max(st.coyoteTicksLeft, 14);
                    st.coyoteTriggered = true;
                    st.impulseScale(4.0F, 1.38F);
                    w.level.sendParticles(ModParticles.TOON_SWEAT.get(),
                            living.getX(), living.getY() + living.getBbHeight() + 0.3, living.getZ(),
                            3, 0.25, 0.2, 0.25, 0.08);
                }
            }
        }

        // Yank surface layer into curling wave blocks, crumble lower layer dynamically downward
        for (int s = -w.halfWidth; s <= w.halfWidth; s++) {
            for (int d = 0; d < w.depth; d++) {
                BlockPos pos = rowCenter.relative(w.right, s).below(d);
                if (!canPull(w.level, pos)) continue;
                BlockState state = w.level.getBlockState(pos);
                w.savedBlocks.put(pos.immutable(), state);
                w.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);

                RugPullBlockEntity blk = ModEntities.RUG_PULL_BLOCK.get().create(w.level);
                if (blk != null) {
                    blk.setPos(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5);
                    boolean surface = (d == 0);
                    float rippleUp = surface ? (0.48F + 0.14F * (float) Math.sin(row * 0.9)) : -0.18F;
                    float pullBack = surface ? 0.38F : 0.08F;
                    float jitter = (s * 0.04F);
                    Vec3 vel = new Vec3(
                            pullDir.x * pullBack + w.right.getStepX() * jitter,
                            rippleUp,
                            pullDir.z * pullBack + w.right.getStepZ() * jitter
                    );
                    blk.configure(state, vel, w.forward, surface ? 26 : 20, surface);
                    w.level.addFreshEntity(blk);
                }
                pulled++;
                w.removedCount++;
            }
        }

        if (pulled > 0) {
            w.level.sendParticles(ModParticles.TOON_DUST.get(),
                    rowCenter.getX() + 0.5, rowCenter.getY() + 1.0, rowCenter.getZ() + 0.5,
                    5, w.halfWidth * 0.65, 0.25, 0.35, 0.06);
        }
        return pulled;
    }

    public static boolean canPull(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) return false;
        BlockState st = level.getBlockState(pos);
        if (st.isAir() || st.getFluidState().isSource()) return false;
        if (st.getDestroySpeed(level, pos) < 0.0F) return false; // skip bedrock, barriers, toon canvas
        return level.getBlockEntity(pos) == null; // never break chests/machines
    }

    public static int restoreLatest(ServerLevel level) {
        ToonStudioSavedData data = ToonStudioSavedData.get(level.getServer());
        String dimKey = level.dimension().location().toString();
        Iterator<ToonStudioSavedData.RugSnapshot> it = data.rugUndoStack.iterator();
        while (it.hasNext()) {
            ToonStudioSavedData.RugSnapshot snap = it.next();
            if (snap.dimension.equals(dimKey)) {
                int count = applyRestore(level, snap);
                it.remove();
                return count;
            }
        }
        return 0;
    }

    private static int applyRestore(ServerLevel level, ToonStudioSavedData.RugSnapshot snap) {
        int count = 0;
        BlockPos first = null;
        for (Map.Entry<BlockPos, BlockState> e : snap.blocks.entrySet()) {
            BlockPos p = e.getKey();
            if (first == null) first = p;
            if (level.getBlockState(p).isAir()) {
                level.setBlock(p, e.getValue(), 3);
                count++;
            }
        }
        if (first != null && count > 0) {
            level.playSound(null, first.getX() + 0.5, first.getY() + 1.0, first.getZ() + 0.5,
                    ModSounds.SQUASH_INFLATE.get(), SoundSource.BLOCKS, 1.0F, 1.1F);
            level.sendParticles(ModParticles.TOON_POW.get(),
                    first.getX() + 0.5, first.getY() + 1.2, first.getZ() + 0.5, 6, 1.5, 0.4, 1.5, 0.05);
        }
        return count;
    }
}
