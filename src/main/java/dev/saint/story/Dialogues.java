package dev.saint.story;

import dev.saint.entity.SfNpc;
import dev.saint.net.Net;
import dev.saint.story.Quests.Quest;
import dev.saint.story.Quests.Step;
import dev.saint.story.Quests.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Conversation sessions: a run of pages, then optional choices. */
public final class Dialogues {
    public record Page(String speaker, String text) {
    }

    public record Opt(String label, Consumer<ServerPlayer> action) {
    }

    private static final class Session {
        int npcId;
        String subtitle;
        final List<Page> pages = new ArrayList<>();
        final List<Opt> opts = new ArrayList<>();
        Consumer<ServerPlayer> onEnd;
        int pos;
        SfNpc npc;
    }

    private static final Map<UUID, Session> OPEN = new HashMap<>();
    private static final Pattern SPEAKER = Pattern.compile("^([A-Z][A-Za-z' -]{1,30}): (.*)$");

    private static void addLines(Session s, String npcName, String[] lines) {
        for (String l : lines) {
            if (l.startsWith("~")) {
                s.pages.add(new Page("You", l.substring(1).trim()));
                continue;
            }
            var m = SPEAKER.matcher(l);
            if (m.matches()) s.pages.add(new Page(m.group(1), m.group(2)));
            else s.pages.add(new Page(npcName, l));
        }
    }

    public static void open(ServerPlayer p, SfNpc npc) {
        Session s = build(p, npc);
        begin(p, s);
    }

    private static void begin(ServerPlayer p, Session s) {
        OPEN.put(p.getUUID(), s);
        send(p, s);
    }

    public static boolean isOpen(ServerPlayer p) {
        return OPEN.containsKey(p.getUUID());
    }

    private static void send(ServerPlayer p, Session s) {
        Page pg = s.pages.get(s.pos);
        boolean last = s.pos == s.pages.size() - 1;
        List<String> ch = new ArrayList<>();
        if (!last) ch.add("Continue");
        else if (s.opts.isEmpty()) ch.add("Farewell");
        else for (Opt o : s.opts) ch.add(o.label());
        Net.send(p, new Net.Dialogue(s.npcId, pg.speaker(), s.subtitle, pg.text(), ch));
    }

    private static void close(ServerPlayer p) {
        Session s = OPEN.remove(p.getUUID());
        if (s != null && s.npc != null) s.npc.stopTalking();
        Net.send(p, new Net.Close());
    }

    public static void choose(ServerPlayer p, int idx) {
        Session s = OPEN.get(p.getUUID());
        if (s == null) return;
        if (idx < 0) {
            OPEN.remove(p.getUUID());
            if (s.npc != null) s.npc.stopTalking();
            return;
        }
        boolean last = s.pos == s.pages.size() - 1;
        if (!last) {
            s.pos++;
            if (s.npc != null) s.npc.talkTo(p);
            send(p, s);
            return;
        }
        if (s.opts.isEmpty()) {
            OPEN.remove(p.getUUID());
            if (s.npc != null) s.npc.stopTalking();
            Net.send(p, new Net.Close());
            if (s.onEnd != null) s.onEnd.accept(p);
            return;
        }
        if (idx >= s.opts.size()) idx = s.opts.size() - 1;
        Opt o = s.opts.get(idx);
        OPEN.remove(p.getUUID());
        if (o.action() != null) o.action().accept(p);
        if (!OPEN.containsKey(p.getUUID())) {
            if (s.npc != null) s.npc.stopTalking();
            Net.send(p, new Net.Close());
        }
    }

    // ---- building what an NPC says ----

    private static Session build(ServerPlayer p, SfNpc npc) {
        Session s = new Session();
        s.npc = npc;
        s.npcId = npc.getId();
        String name = npc.getCustomName() == null ? npc.race().label : npc.getCustomName().getString();
        String talk = npc.talk;
        var who = Named.get(talk);
        s.subtitle = who == null ? npc.race().label : npc.race().label + (npc.role() == SfNpc.Role.MERCHANT ? " Merchant" : "");

        // 1. a story or side quest step waiting for this person
        for (Quest q : Quests.ALL.values()) {
            Step st = Story.current(p, q);
            if (st != null && st.type() == Type.TALK && st.arg().equals(talk) && !talk.isEmpty()) {
                addLines(s, name, st.lines());
                s.onEnd = pl -> Story.completeStep(pl, q);
                return s;
            }
        }
        // 2. a side quest this person can offer
        for (Quest q : Quests.ALL.values()) {
            if (!q.side || !q.giver.equals(talk) || Journal.state(p, q.id) != Journal.NOT_STARTED) continue;
            if (q.after != null && !Story.done(p, q.after)) continue;
            s.pages.add(new Page(name, q.blurb));
            s.opts.add(new Opt("Accept: " + q.title, pl -> Story.start(pl, q)));
            s.opts.add(new Opt("Not now", null));
            return s;
        }
        // 3. everyday conversation
        if (who != null && who.lore().length > 0) {
            String[] lore = who.lore();
            s.pages.add(new Page(name, lore[npc.getRandom().nextInt(lore.length)]));
        } else {
            s.pages.add(new Page(name, dev.saint.entity.Barks.line(npc.race(), npc.getRandom())));
        }
        if (Shop.STOCK.containsKey(talk)) s.opts.add(new Opt("Browse wares", pl -> shop(pl, npc, "What can I get for you?")));
        s.opts.add(new Opt("Goodbye", null));
        return s;
    }

    private static void shop(ServerPlayer p, SfNpc npc, String line) {
        Session s = new Session();
        s.npc = npc;
        s.npcId = npc.getId();
        String name = npc.getCustomName() == null ? "Merchant" : npc.getCustomName().getString();
        s.subtitle = "You have " + Shop.coins(p) + " gold";
        s.pages.add(new Page(name, line));
        for (Shop.Ware w : Shop.STOCK.getOrDefault(npc.talk, List.of())) {
            s.opts.add(new Opt(Shop.name(w.item()) + "  -  " + w.price() + " gold", pl -> {
                if (Shop.pay(pl, w.price())) {
                    Shop.give(pl, w.item(), 1);
                    shop(pl, npc, "A fine choice.");
                } else shop(pl, npc, "You are short on gold, friend.");
            }));
        }
        s.opts.add(new Opt("Done", null));
        begin(p, s);
    }

    public static void openWaypoints(ServerPlayer p) {
        Session s = new Session();
        s.npcId = -1;
        s.subtitle = "Waypoint Scroll";
        s.pages.add(new Page("Waypoint Scroll", "Where would you like to go? The scroll is spent when you arrive."));
        for (Waypoints.Wp w : Waypoints.ALL.values()) {
            if (!Journal.waypoint(p, w.id())) continue;
            s.opts.add(new Opt(w.name(), pl -> {
                if (!consumeScroll(pl)) {
                    pl.sendSystemMessage(net.minecraft.network.chat.Component.literal("You need a Waypoint Scroll."));
                    return;
                }
                Waypoints.teleport(pl, w);
            }));
        }
        if (s.opts.isEmpty()) s.pages.set(0, new Page("Waypoint Scroll", "You have not found any waypoints yet. Visit a kingdom or touch a shrine."));
        s.opts.add(new Opt("Never mind", null));
        begin(p, s);
    }

    private static boolean consumeScroll(ServerPlayer p) {
        for (ItemStack st : p.getInventory().items) {
            if (st.is(dev.saint.Reg.WAYPOINT_SCROLL.get())) {
                st.shrink(1);
                return true;
            }
        }
        return false;
    }

    private Dialogues() {
    }
}
