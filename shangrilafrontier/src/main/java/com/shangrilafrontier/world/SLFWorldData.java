package com.shangrilafrontier.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class SLFWorldData extends SavedData {
    private static final String NAME = "slf_world_data";
    public boolean plazaBuilt = false;

    public static SLFWorldData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
            SLFWorldData::load, SLFWorldData::new, NAME);
    }

    public static SLFWorldData load(CompoundTag tag) {
        SLFWorldData d = new SLFWorldData();
        d.plazaBuilt = tag.getBoolean("plazaBuilt");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("plazaBuilt", plazaBuilt);
        return tag;
    }
}
