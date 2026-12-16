package dev.saint.story;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** A player's story state, kept in their persistent data under "sf". */
public final class Journal {
    public static final int NOT_STARTED = -2, DONE = -1;

    public static CompoundTag root(ServerPlayer p) {
        CompoundTag pd = p.getPersistentData();
        if (!pd.contains("sf", 10)) pd.put("sf", new CompoundTag());
        return pd.getCompound("sf");
    }

    private static CompoundTag sec(ServerPlayer p, String k) {
        CompoundTag r = root(p);
        if (!r.contains(k, 10)) r.put(k, new CompoundTag());
        return r.getCompound(k);
    }

    public static int state(ServerPlayer p, String quest) {
        CompoundTag q = sec(p, "q");
        return q.contains(quest) ? q.getInt(quest) : NOT_STARTED;
    }

    public static void setState(ServerPlayer p, String quest, int v) {
        sec(p, "q").putInt(quest, v);
    }

    public static int prog(ServerPlayer p, String quest) {
        return sec(p, "g").getInt(quest);
    }

    public static void setProg(ServerPlayer p, String quest, int v) {
        sec(p, "g").putInt(quest, v);
    }

    public static boolean flag(ServerPlayer p, String f) {
        return sec(p, "f").getBoolean(f);
    }

    public static void setFlag(ServerPlayer p, String f) {
        sec(p, "f").putBoolean(f, true);
    }

    public static boolean waypoint(ServerPlayer p, String id) {
        return sec(p, "w").getBoolean(id);
    }

    public static void setWaypoint(ServerPlayer p, String id) {
        sec(p, "w").putBoolean(id, true);
    }

    public static void copy(ServerPlayer from, ServerPlayer to) {
        CompoundTag a = from.getPersistentData();
        if (a.contains("sf", 10)) to.getPersistentData().put("sf", a.getCompound("sf").copy());
    }

    private Journal() {
    }
}
