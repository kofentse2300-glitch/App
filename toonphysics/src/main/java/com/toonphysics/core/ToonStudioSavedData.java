package com.toonphysics.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent server-side store for:
 *  - Global AnimationProfile
 *  - Per-species and per-entity MobRigConfigs (body-part rearrangements & anim overrides)
 *  - Registered Cartoon Pocket Studio rooms & their custom physics modes
 *  - Recent rug-pull undo snapshots (in-memory ring buffer of last 6 pulls)
 */
public class ToonStudioSavedData extends SavedData {
    public static final String DATA_NAME = "toonphysics_studio";

    public AnimationProfile globalProfile = AnimationProfile.preset("classic");
    public final Map<String, MobRigConfig> entityRigs = new LinkedHashMap<>();  // key: entity UUID string
    public final Map<String, MobRigConfig> speciesRigs = new LinkedHashMap<>(); // key: minecraft:zombie
    public final List<PocketZone> pockets = new ArrayList<>();
    public int nextPocketIndex = 0;

    // Runtime undo ring buffer for terrain rug pulls (not bloat-saved to disk)
    public final Deque<RugSnapshot> rugUndoStack = new ArrayDeque<>();

    public static class PocketZone {
        public int id;
        public String dimension;
        public BlockPos min;
        public BlockPos max;
        public PocketPhysicsMode mode;

        public PocketZone(int id, String dimension, BlockPos min, BlockPos max, PocketPhysicsMode mode) {
            this.id = id;
            this.dimension = dimension;
            this.min = min;
            this.max = max;
            this.mode = mode == null ? PocketPhysicsMode.BOUNCY_LOW_G : mode;
        }

        public boolean contains(String dim, double x, double y, double z) {
            return dimension.equals(dim)
                    && x >= min.getX() && x <= max.getX() + 1
                    && y >= min.getY() && y <= max.getY() + 1
                    && z >= min.getZ() && z <= max.getZ() + 1;
        }

        public CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.putInt("id", id);
            t.putString("dim", dimension);
            t.put("min", NbtUtils.writeBlockPos(min));
            t.put("max", NbtUtils.writeBlockPos(max));
            t.putInt("mode", mode.ordinal());
            return t;
        }

        public static PocketZone fromTag(CompoundTag t) {
            return new PocketZone(
                    t.getInt("id"),
                    t.getString("dim"),
                    NbtUtils.readBlockPos(t.getCompound("min")),
                    NbtUtils.readBlockPos(t.getCompound("max")),
                    PocketPhysicsMode.byOrdinal(t.getInt("mode"))
            );
        }
    }

    public static class RugSnapshot {
        public final String dimension;
        public final Map<BlockPos, BlockState> blocks;
        public int autoRestoreTicksLeft;

        public RugSnapshot(String dimension, Map<BlockPos, BlockState> blocks, int autoRestoreTicksLeft) {
            this.dimension = dimension;
            this.blocks = blocks;
            this.autoRestoreTicksLeft = autoRestoreTicksLeft;
        }
    }

    public static ToonStudioSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(ToonStudioSavedData::load, ToonStudioSavedData::new, DATA_NAME);
    }

    public PocketPhysicsMode physicsModeAt(String dim, double x, double y, double z) {
        for (PocketZone zne : pockets) {
            if (zne.contains(dim, x, y, z)) {
                return zne.mode;
            }
        }
        return PocketPhysicsMode.NORMAL;
    }

    public PocketPhysicsMode cyclePocketModeAt(String dim, double x, double y, double z) {
        for (PocketZone zne : pockets) {
            if (zne.contains(dim, x, y, z)) {
                int next = (zne.mode.ordinal() + 1) % PocketPhysicsMode.values().length;
                if (next == 0) next = 1;
                zne.mode = PocketPhysicsMode.byOrdinal(next);
                setDirty();
                return zne.mode;
            }
        }
        return null;
    }

    public void pushRugSnapshot(RugSnapshot snap) {
        while (rugUndoStack.size() >= 6) {
            rugUndoStack.removeLast();
        }
        rugUndoStack.addFirst(snap);
    }

    public CompoundTag writeStudioSyncTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("global", globalProfile.toTag());
        CompoundTag er = new CompoundTag();
        for (Map.Entry<String, MobRigConfig> e : entityRigs.entrySet()) {
            if (!e.getValue().isEmpty()) {
                er.put(e.getKey(), e.getValue().toTag());
            }
        }
        tag.put("entities", er);
        CompoundTag sr = new CompoundTag();
        for (Map.Entry<String, MobRigConfig> e : speciesRigs.entrySet()) {
            if (!e.getValue().isEmpty()) {
                sr.put(e.getKey(), e.getValue().toTag());
            }
        }
        tag.put("species", sr);
        return tag;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("studio", writeStudioSyncTag());
        tag.putInt("nextPocket", nextPocketIndex);
        ListTag pl = new ListTag();
        for (PocketZone pz : pockets) {
            pl.add(pz.toTag());
        }
        tag.put("pockets", pl);
        return tag;
    }

    public static ToonStudioSavedData load(CompoundTag tag) {
        ToonStudioSavedData d = new ToonStudioSavedData();
        CompoundTag st = tag.getCompound("studio");
        if (st.contains("global")) {
            d.globalProfile = AnimationProfile.fromTag(st.getCompound("global"));
        }
        CompoundTag er = st.getCompound("entities");
        for (String k : er.getAllKeys()) {
            d.entityRigs.put(k, MobRigConfig.fromTag(er.getCompound(k)));
        }
        CompoundTag sr = st.getCompound("species");
        for (String k : sr.getAllKeys()) {
            d.speciesRigs.put(k, MobRigConfig.fromTag(sr.getCompound(k)));
        }
        d.nextPocketIndex = tag.getInt("nextPocket");
        ListTag pl = tag.getList("pockets", Tag.TAG_COMPOUND);
        for (int i = 0; i < pl.size(); i++) {
            d.pockets.add(PocketZone.fromTag(pl.getCompound(i)));
        }
        return d;
    }
}
