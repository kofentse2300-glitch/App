package dev.relics.arcane;

import dev.relics.arcane.item.RelicItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Server side of every move: which one a player is charging, and each move's own cooldown. */
public final class Casting {
    private record Active(Player player, RelicItem item, int move, long start) {}

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static final Map<String, Long> READY = new HashMap<>();
    private static final Map<UUID, ArrayDeque<Vec3>> TRAIL = new HashMap<>();

    public static void begin(Player p, int move) {
        if (!(p.level() instanceof ServerLevel level) || p.isSpectator() || move < 0 || move > 3) return;
        if (!(p.getMainHandItem().getItem() instanceof RelicItem item) || ACTIVE.containsKey(p.getUUID())) return;
        if (level.getGameTime() < READY.getOrDefault(key(p, item, move), 0L)) {
            p.displayClientMessage(Component.translatable("message.arcanerelics.recharging"), true);
            return;
        }
        ACTIVE.put(p.getUUID(), new Active(p, item, move, level.getGameTime()));
        item.began(level, p, move);
    }

    /** move -1 ends whatever is active. */
    public static void end(Player p, int move) {
        Active a = ACTIVE.get(p.getUUID());
        if (a == null || (move >= 0 && a.move() != move) || !(p.level() instanceof ServerLevel level)) return;
        ACTIVE.remove(p.getUUID());
        int ticks = (int) (level.getGameTime() - a.start());
        int cooldown = a.item().cast(level, p, a.move(), Math.min(1f, ticks / 30f), ticks);
        READY.put(key(p, a.item(), a.move()), level.getGameTime() + cooldown);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
    }

    public static boolean isHolding(Player p, RelicItem item, int move) {
        Active a = p == null ? null : ACTIVE.get(p.getUUID());
        return a != null && a.item() == item && a.move() == move;
    }

    public static void tick() {
        for (Active a : new ArrayList<>(ACTIVE.values())) {
            Player p = a.player();
            if (p.isRemoved() || !p.isAlive() || p.getMainHandItem().getItem() != a.item()) ACTIVE.remove(p.getUUID());
            else if (p.level() instanceof ServerLevel level)
                a.item().holding(level, p, a.move(), (int) (level.getGameTime() - a.start()));
        }
    }

    /** Remembers the last five seconds of movement for the Hourglass rewind. */
    public static void record(Player p) {
        if (p.tickCount % 10 != 0) return;
        ArrayDeque<Vec3> t = TRAIL.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        t.addLast(p.position());
        while (t.size() > 10) t.removeFirst();
    }

    public static Vec3 rewindPoint(Player p) {
        ArrayDeque<Vec3> t = TRAIL.get(p.getUUID());
        Vec3 v = t == null || t.isEmpty() ? null : t.peekFirst();
        if (t != null) t.clear();
        return v;
    }

    private static String key(Player p, RelicItem item, int move) {
        return p.getUUID() + item.getDescriptionId() + move;
    }

    public static void clear() {
        ACTIVE.clear();
        READY.clear();
        TRAIL.clear();
    }
}
