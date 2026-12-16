package dev.saint.story;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

/** World-wide state: which puzzles are solved, which elements are lit. */
public class SfData extends SavedData {
    public final Set<String> solved = new HashSet<>();
    public final Set<String> lit = new HashSet<>();

    public static SfData get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(SfData::load, SfData::new, "saintfrontier");
    }

    public static SfData load(CompoundTag t) {
        SfData d = new SfData();
        for (Tag x : t.getList("solved", Tag.TAG_STRING)) d.solved.add(x.getAsString());
        for (Tag x : t.getList("lit", Tag.TAG_STRING)) d.lit.add(x.getAsString());
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag a = new ListTag();
        for (String s : solved) a.add(StringTag.valueOf(s));
        t.put("solved", a);
        ListTag b = new ListTag();
        for (String s : lit) b.add(StringTag.valueOf(s));
        t.put("lit", b);
        return t;
    }
}
