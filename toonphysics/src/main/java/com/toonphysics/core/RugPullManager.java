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

/** Rippling high-crest cartoon terrain rug pulls with auto-restore & synchronized mob coyote hangs! */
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

        ActiveWave(ServerLevel level, UUID casterId, BlockPos origin, Direction forward, int width, int length, int depth) {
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
        if (!forward.getAxis().isHorizontal()) forward = Direction.NORTH;
        ActiveWave wave = new ActiveWave(level, caster == null ? null : caster.getUUID(),
                startFloor, forward,
                ToonConfig.RUG_PULL_WIDTH.get(), ToonConfig.RUG_PULL_LENGTH.get(), ToonConfig.RUG_PULL_DEPTH.get());
        ACTIVE_WAVES.add(wave);
        level.playSound(null, startFloor.getX() + 0.5, startFloor.getY() + 1.0, startFloor.getZ() + 0.5,
                ModSounds.RUG_PULL.get(), SoundSource.BLOCKS, 1.35F, 0.98F);
        level.sendParticles(ModParticles.TOON_DUST.get(),
                startFloor.getX() + 0.5, startFloor.getY() + 1.1, startFloor.getZ() + 0.5, 16, 1.0, 0.25, 1.0, 0.12);
        return true;
    }

    public static int tickWaves(ServerLevel level) {
        int totalPulled = 0;
        Iterator<ActiveWave> it = ACTIVE_WAVES.iterator();
        while (it.hasNext()) {
            ActiveWave w = it.next();
            if (w.level != level) continue;
            if (w.currentRow < w.length) {
                totalPulled += pullRow(w, w.currentRow);
                w.currentRow++;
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
        return totalPulled;
    }

    private static int pullRow(ActiveWave w, int row) {
        int pulled = 0;
        Vec3 pullDir = Vec3.atLowerCornerOf(w.forward.getOpposite().getNormal());
        BlockPos rowCenter = w.origin.relative(w.forward, row);

        double ex = w.forward.getAxis() == Direction.Axis.Z ? (w.halfWidth + 0.85) : 1.05;
        double ez = w.forward.getAxis() == Direction.Axis.X ? (w.halfWidth + 0.85) : 1.05;
        AABB strip = new AABB(rowCenter).inflate(ex, 2.2, ez);
        for (Entity e : w.level.getEntitiesOfClass(Entity.class, strip,
                ent -> ent.isAlive() && !(ent instanceof RugPullBlockEntity))) {
            boolean isCaster = w.casterId != null && w.casterId.equals(e.getUUID());
            if (isCaster && row == 0) {
                e.setDeltaMovement(pullDir.scale(0.52).add(0, 0.36, 0));
                e.hurtMarked = true;
            } else if (!isCaster) {
                // Fling victims sky-high into synchronized coyote-time suspension!
                e.setDeltaMovement(pullDir.scale(0.42).add(0, 0.92, 0));
                e.hurtMarked = true;
                if (e instanceof LivingEntity living) {
                    EntityCartoonState st = CartoonPhysicsManager.getState(living);
                    st.coyoteTicksLeft = Math.max(st.coyoteTicksLeft, 22);
                    st.coyoteTriggered = true;
                    st.impulseScale(6.2F, 1.65F);
                    CartoonPhysicsManager.syncState(living, st);
                    CartoonPhysicsManager.sendWord(w.level, living.getX(), living.getY() + living.getBbHeight() + 0.7,
                            living.getZ(), ComicWord.YIKES, 1.05F);
                    w.level.sendParticles(ModParticles.TOON_SWEAT.get(),
                            living.getX(), living.getY() + living.getBbHeight() + 0.35, living.getZ(), 4, 0.25, 0.2, 0.25, 0.10);
                }
            }
        }

        // Tall billowing sine-wave carpet crest curling backward toward caster!
        float crest = (float) Math.sin(((row + 1.0) / (w.length + 1.0)) * Math.PI);
        for (int s = -w.halfWidth; s <= w.halfWidth; s++) {
            for (int d = 0; d < w.depth; d++) {
                BlockPos pos = rowCenter.relative(w.right, s).below(d);
                if (!canPull(w.level, pos)) continue;
                BlockState state = w.level.getBlockState(pos);
                w.savedBlocks.put(pos.immutable(), state);
                w.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);

                RugPullBlockEntity blk = ModEntities.RUG_PULL_BLOCK.get().create(w.level);
                if (blk != null) {
                    blk.setPos(pos.getX() + 0.5, pos.getY() + 0.08, pos.getZ() + 0.5);
                    boolean surface = (d == 0);
                    float edgeCurl = 1.0F + 0.18F * (Math.abs(s) / Math.max(1.0F, w.halfWidth));
                    float rippleUp = surface ? ((0.68F + 0.32F * crest) * edgeCurl) : (-0.12F - d * 0.08F);
                    float pullBack = surface ? (0.58F + 0.14F * crest) : 0.12F;
                    float fan = s * 0.055F;
                    Vec3 vel = new Vec3(
                            pullDir.x * pullBack + w.right.getStepX() * fan,
                            rippleUp,
                            pullDir.z * pullBack + w.right.getStepZ() * fan);
                    blk.configure(state, vel, w.forward, surface ? 32 : 22, surface);
                    w.level.addFreshEntity(blk);
                }
                pulled++;
            }
        }
        if (pulled > 0) {
            w.level.sendParticles(ModParticles.TOON_DUST.get(),
                    rowCenter.getX() + 0.5, rowCenter.getY() + 1.05, rowCenter.getZ() + 0.5,
                    8, w.halfWidth * 0.72, 0.32, 0.45, 0.10);
        }
        return pulled;
    }

    public static boolean canPull(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) return false;
        BlockState st = level.getBlockState(pos);
        if (st.isAir() || st.getFluidState().isSource()) return false;
        if (st.getDestroySpeed(level, pos) < 0.0F) return false;
        return level.getBlockEntity(pos) == null;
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
                    ModSounds.SQUASH_INFLATE.get(), SoundSource.BLOCKS, 1.1F, 1.15F);
            CartoonPhysicsManager.sendWord(level, first.getX() + 0.5, first.getY() + 1.6, first.getZ() + 0.5,
                    ComicWord.ZIP, 1.05F);
            level.sendParticles(ModParticles.TOON_POW.get(),
                    first.getX() + 0.5, first.getY() + 1.2, first.getZ() + 0.5, 8, 1.8, 0.5, 1.8, 0.06);
        }
        return count;
    }
}
