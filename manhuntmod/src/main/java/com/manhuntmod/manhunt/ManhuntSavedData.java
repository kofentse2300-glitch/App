package com.manhuntmod.manhunt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ManhuntSavedData extends SavedData {
    public enum State { IDLE, ACTIVE, PAUSED }

    public State state = State.IDLE;
    public int difficulty = 1; // 0=Standard, 1=Relentless, 2=Nightmare
    public long elapsedTicks = 0;
    public int wave = 1;
    public final Set<UUID> hunterIds = new HashSet<>();

    public static ManhuntSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(ManhuntSavedData::load, ManhuntSavedData::new, "manhuntprotocol_state");
    }

    public static ManhuntSavedData load(CompoundTag tag) {
        ManhuntSavedData d = new ManhuntSavedData();
        int st = tag.getInt("State");
        d.state = State.values()[Math.max(0, Math.min(State.values().length - 1, st))];
        d.difficulty = tag.getInt("Diff");
        d.elapsedTicks = tag.getLong("Elapsed");
        d.wave = Math.max(1, tag.getInt("Wave"));
        ListTag list = tag.getList("Hunters", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            try {
                d.hunterIds.add(UUID.fromString(list.getString(i)));
            } catch (IllegalArgumentException ignored) {}
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("State", state.ordinal());
        tag.putInt("Diff", difficulty);
        tag.putLong("Elapsed", elapsedTicks);
        tag.putInt("Wave", wave);
        ListTag list = new ListTag();
        for (UUID id : hunterIds) {
            list.add(StringTag.valueOf(id.toString()));
        }
        tag.put("Hunters", list);
        return tag;
    }
}
