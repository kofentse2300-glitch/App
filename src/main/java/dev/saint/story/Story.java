package dev.saint.story;

import dev.saint.SaintFrontier;
import dev.saint.net.Net;
import dev.saint.story.Quests.Quest;
import dev.saint.story.Quests.Step;
import dev.saint.story.Quests.Type;
import dev.saint.world.PuzzleSites;
import dev.saint.world.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** The quest engine: starting quests, watching their steps, rewarding them and telling the client. */
public final class Story {
    private Story() {
    }

    public static boolean inWorld(ServerPlayer p) {
        return p.level().dimension().equals(SaintFrontier.DIM);
    }

    // ---- lookups ----

    public static Step current(ServerPlayer p, Quest q) {
        int st = Journal.state(p, q.id);
        return st >= 0 && st < q.steps.size() ? q.steps.get(st) : null;
    }

    public static boolean active(ServerPlayer p, Quest q) {
        return Journal.state(p, q.id) >= 0;
    }

    public static boolean done(ServerPlayer p, String id) {
        return Journal.state(p, id) == Journal.DONE;
    }

    public static int count(ServerPlayer p, String item) {
        int n = 0;
        var inv = p.getInventory();
        for (ItemStack s : inv.items) if (matches(s, item)) n += s.getCount();
        for (ItemStack s : inv.offhand) if (matches(s, item)) n += s.getCount();
        return n;
    }

    private static boolean matches(ItemStack s, String id) {
        if (s.isEmpty()) return false;
        var k = ForgeRegistries.ITEMS.getKey(s.getItem());
        return k != null && k.toString().equals(id);
    }

    private static void take(ServerPlayer p, String item, int n) {
        int left = n;
        for (ItemStack s : p.getInventory().items) {
            if (left <= 0) return;
            if (matches(s, item)) {
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
    }

    // ---- lifecycle ----

    public static void start(ServerPlayer p, Quest q) {
        if (Journal.state(p, q.id) != Journal.NOT_STARTED) return;
        Journal.setState(p, q.id, 0);
        Journal.setProg(p, q.id, 0);
        for (String[] it : q.startItems) Shop.give(p, it[0], Integer.parseInt(it[1]));
        Net.toast(p, q.title, q.side ? "Side quest started" : Quests.CHAPTERS[q.chapter], 0);
        refresh(p);
    }

    /** Starts every story quest whose predecessor is done. */
    public static void autoStart(ServerPlayer p) {
        for (Quest q : Quests.ALL.values()) {
            if (q.side || Journal.state(p, q.id) != Journal.NOT_STARTED) continue;
            if (q.after == null || done(p, q.after)) start(p, q);
        }
    }

    public static void completeStep(ServerPlayer p, Quest q) {
        int st = Journal.state(p, q.id);
        if (st < 0 || st >= q.steps.size()) return;
        Step s = q.steps.get(st);
        if (s.type() == Type.COLLECT && s.consume()) take(p, s.arg(), s.n());
        Journal.setProg(p, q.id, 0);
        if (st + 1 >= q.steps.size()) finish(p, q);
        else {
            Journal.setState(p, q.id, st + 1);
            Net.toast(p, "Objective", q.steps.get(st + 1).text(), 2);
        }
        refresh(p);
    }

    private static void finish(ServerPlayer p, Quest q) {
        Journal.setState(p, q.id, Journal.DONE);
        if (q.coins > 0) Shop.give(p, "saintfrontier:gold_coin", q.coins);
        for (String[] it : q.items) Shop.give(p, it[0], Integer.parseInt(it[1]));
        for (String f : q.flags) {
            Journal.setFlag(p, f);
            if (f.startsWith("form_")) p.sendSystemMessage(Component.literal("You have unlocked a new transformation."));
        }
        Net.toast(p, "Quest complete: " + q.title, q.coins > 0 ? "+" + q.coins + " gold" : "", 0);
        autoStart(p);
    }

    /** testing helper: plays a quest to its end, setting any flags it waits for */
    public static void cheatComplete(ServerPlayer p, Quest q) {
        start(p, q);
        int guard = 0;
        while (Journal.state(p, q.id) >= 0 && guard++ < 40) {
            Step st = q.steps.get(Journal.state(p, q.id));
            if (st.type() == Type.FLAG) Journal.setFlag(p, st.arg());
            if (st.type() == Type.USE) Journal.setFlag(p, "use_" + st.arg());
            completeStep(p, q);
        }
    }

    public static void setFlag(ServerPlayer p, String flag) {
        Journal.setFlag(p, flag);
        refresh(p);
    }

    /** Checks every active quest step that completes by itself, then tells the client. */
    public static void refresh(ServerPlayer p) {
        boolean again = true;
        int guard = 0;
        while (again && guard++ < 12) {
            again = false;
            for (Quest q : Quests.ALL.values()) {
                Step s = current(p, q);
                if (s == null) continue;
                if (stepDone(p, q, s)) {
                    // completing may start new quests, so restart the scan
                    int st = Journal.state(p, q.id);
                    if (st + 1 >= q.steps.size()) {
                        completeStepQuiet(p, q);
                    } else completeStepQuiet(p, q);
                    again = true;
                    break;
                }
            }
        }
        sync(p);
    }

    private static void completeStepQuiet(ServerPlayer p, Quest q) {
        int st = Journal.state(p, q.id);
        Step s = q.steps.get(st);
        if (s.type() == Type.COLLECT && s.consume()) take(p, s.arg(), s.n());
        Journal.setProg(p, q.id, 0);
        if (st + 1 >= q.steps.size()) finish(p, q);
        else {
            Journal.setState(p, q.id, st + 1);
            Net.toast(p, "Objective", q.steps.get(st + 1).text(), 2);
        }
    }

    private static boolean stepDone(ServerPlayer p, Quest q, Step s) {
        switch (s.type()) {
            case TALK:
                return false;
            case GO: {
                if (!inWorld(p)) return false;
                double dx = p.getX() - s.x(), dz = p.getZ() - s.z();
                if (dx * dx + dz * dz > (double) s.r() * s.r()) return false;
                return s.y() == Quests.ANY_Y || Math.abs(p.getY() - s.y()) <= 30;
            }
            case COLLECT: {
                for (String it : s.arg().split(",")) if (count(p, it) < s.n()) return false;
                return true;
            }
            case KILL:
                return Journal.prog(p, q.id) >= s.n();
            case PUZZLE:
                return Puzzles.solved(p.server, s.arg());
            case FLAG:
                return Journal.flag(p, s.arg());
            case USE:
                return Journal.flag(p, "use_" + s.arg());
        }
        return false;
    }

    // ---- events ----

    public static void onKill(ServerPlayer p, String kind) {
        boolean any = false;
        for (Quest q : Quests.ALL.values()) {
            Step s = current(p, q);
            if (s != null && s.type() == Type.KILL && s.arg().equals(kind) && Journal.prog(p, q.id) < s.n()) {
                Journal.setProg(p, q.id, Journal.prog(p, q.id) + 1);
                any = true;
            }
        }
        if (any) refresh(p);
    }

    public static void touchAltar(ServerPlayer p) {
        Journal.setFlag(p, "use_altar");
        if (!Journal.flag(p, "got_star_steel")) {
            Journal.setFlag(p, "got_star_steel");
            Shop.give(p, "saintfrontier:star_steel", 1);
            p.sendSystemMessage(Component.literal("The star-blade rises out of the altar. It is warm, and it knows your name."));
            Net.toast(p, "Star Steel", "A blade forged from a fallen star", 2);
        }
        Waypoints.unlock(p, "crater", true);
        refresh(p);
    }

    public static void touchShrine(ServerPlayer p, BlockPos pos) {
        Journal.setFlag(p, "use_shrine");
        String id = Waypoints.nearest(p);
        if (id != null) Waypoints.unlock(p, id, true);
        p.displayClientMessage(Component.literal("The shrine remembers you."), true);
        refresh(p);
    }

    public static boolean recall(ServerPlayer p) {
        Dialogues.openWaypoints(p);
        return true;
    }

    // ---- once in a while ----

    public static void tick(ServerPlayer p) {
        if (!inWorld(p)) return;
        autoStart(p);
        dev.saint.cut.Cuts.tick(p);
        dev.saint.boss.Bosses.arenas(p);
        var region = Sites.kingdomAt(p.getX(), p.getZ());
        String last = Journal.root(p).getString("region");
        String now = region == null ? "" : region.name();
        if (!now.equals(last)) {
            Journal.root(p).putString("region", now);
            if (region != null) {
                String seen = "seen_" + region.name();
                if (!Journal.flag(p, seen) && !dev.saint.cut.Cuts.busy(p)) {
                    Journal.setFlag(p, seen);
                    dev.saint.cut.Cuts.kingdom(p, region);
                } else {
                    dev.saint.cut.Cuts.title(p, region.title, region.subtitle);
                }
                String wp = switch (region) {
                    case SAINT -> "capital";
                    case DOCKS -> "docks";
                    case PEAKS -> "peaks";
                    case FOREST -> "forest";
                    case HELL -> "hell";
                };
                Waypoints.unlock(p, wp, false);
            }
        }
        for (var w : Waypoints.ALL.values()) {
            if (w.id().equals("oldhell") && Math.abs(p.getX() - w.x()) < 60 && Math.abs(p.getZ() - w.z()) < 60) Waypoints.unlock(p, "oldhell", true);
        }
        refresh(p);
    }

    // ---- telling the client ----

    private static String objective(ServerPlayer p, Quest q, Step s) {
        String t = s.text();
        if (s.type() == Type.KILL) t += " (" + Math.min(Journal.prog(p, q.id), s.n()) + "/" + s.n() + ")";
        if (s.type() == Type.COLLECT) {
            int have = 0;
            String[] parts = s.arg().split(",");
            if (parts.length == 1) have = Math.min(count(p, s.arg()), s.n());
            if (parts.length == 1) t += " (" + have + "/" + s.n() + ")";
        }
        return t;
    }

    public static void sync(ServerPlayer p) {
        List<Net.QLine> lines = new ArrayList<>();
        String tracked = "";
        for (Quest q : Quests.ALL.values()) {
            int st = Journal.state(p, q.id);
            if (st == Journal.NOT_STARTED) continue;
            if (st == Journal.DONE) {
                lines.add(new Net.QLine(q.id, q.title, q.chapter, 2, "Completed", false, 0, 0, q.side));
                continue;
            }
            Step s = q.steps.get(st);
            boolean target = false;
            double tx = 0, tz = 0;
            switch (s.type()) {
                case TALK -> {
                    var w = Named.get(s.arg());
                    if (w != null) {
                        target = true;
                        tx = w.x();
                        tz = w.z();
                    }
                }
                case GO -> {
                    target = true;
                    tx = s.x();
                    tz = s.z();
                }
                case PUZZLE -> {
                    var d = PuzzleSites.ALL.get(s.arg());
                    if (d != null && !d.pedestals().isEmpty()) {
                        target = true;
                        tx = d.pedestals().get(0).getX();
                        tz = d.pedestals().get(0).getZ();
                    }
                }
                case USE -> {
                    if (s.arg().equals("altar")) {
                        target = true;
                        tx = Sites.CRATER[0];
                        tz = Sites.CRATER[1];
                    }
                }
                default -> {
                }
            }
            lines.add(new Net.QLine(q.id, q.title, q.chapter, 1, objective(p, q, s), target, tx, tz, q.side));
            if (!q.side && tracked.isEmpty()) tracked = q.id;
        }
        if (tracked.isEmpty()) for (Net.QLine l : lines) if (l.status() == 1) {
            tracked = l.id();
            break;
        }
        Net.send(p, new Net.Quests(lines, tracked));
    }
}
