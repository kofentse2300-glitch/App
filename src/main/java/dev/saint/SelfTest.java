package dev.saint;

import dev.saint.entity.Ents;
import dev.saint.entity.Kind;
import dev.saint.entity.Race;
import dev.saint.entity.SfMonster;
import dev.saint.entity.SfNpc;
import dev.saint.story.Named;
import dev.saint.story.Quests;
import dev.saint.world.PuzzleSites;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.apache.logging.log4j.LogManager;

import java.util.ArrayList;
import java.util.List;

/** Used only by the build server: checks the story data and the entities, then stops the server. */
public final class SelfTest {
    private static int ticks = -1;

    @SubscribeEvent
    public static void started(ServerStartedEvent e) {
        if (Boolean.getBoolean("saintfrontier.selftest")) ticks = 0;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (ticks < 0 || e.phase != TickEvent.Phase.END) return;
        if (++ticks != 80) return;
        List<String> bad = new ArrayList<>();
        try {
            check(e.getServer(), bad);
        } catch (Throwable t) {
            bad.add("exception " + t);
            LogManager.getLogger().error("selftest", t);
        }
        LogManager.getLogger().info(bad.isEmpty() ? "SELFTEST OK: story data valid, entities work ({} quests)" : "SELFTEST FAIL: " + bad, Quests.ALL.size());
        e.getServer().halt(false);
    }

    private static void check(MinecraftServer s, List<String> bad) {
        for (var q : Quests.ALL.values()) {
            if (q.after != null && !Quests.ALL.containsKey(q.after)) bad.add(q.id + " has unknown prerequisite " + q.after);
            if (q.steps.isEmpty()) bad.add(q.id + " has no steps");
            if (q.side && Named.get(q.giver) == null) bad.add(q.id + " has unknown giver");
            for (var st : q.steps) {
                switch (st.type()) {
                    case TALK -> {
                        if (Named.get(st.arg()) == null) bad.add(q.id + " talks to unknown " + st.arg());
                        if (st.lines() == null || st.lines().length == 0) bad.add(q.id + " has an empty conversation");
                    }
                    case PUZZLE -> {
                        if (!PuzzleSites.ALL.containsKey(st.arg())) bad.add(q.id + " uses unknown puzzle " + st.arg());
                    }
                    case KILL -> {
                        if (Kind.byId(st.arg()) == null) bad.add(q.id + " hunts unknown " + st.arg());
                    }
                    case COLLECT -> {
                        for (String it : st.arg().split(","))
                            if (dev.saint.story.Shop.item(it) == null) bad.add(q.id + " wants unknown item " + it);
                    }
                    default -> {
                    }
                }
            }
            for (String[] it : q.items) if (dev.saint.story.Shop.item(it[0]) == null) bad.add(q.id + " rewards unknown item " + it[0]);
        }
        int main = 0;
        for (int ch = 1; ch <= 7; ch++) {
            int n = Quests.chapter(ch).size();
            if (n < 4 || n > 7) bad.add("chapter " + ch + " has " + n + " quests");
            main += n;
        }
        // the chain must be a single line from c1_starfall to c7_home
        String at = "c1_starfall";
        int hops = 1;
        outer:
        while (!at.equals("c7_home")) {
            for (var q : Quests.ALL.values()) {
                if (!q.side && at.equals(q.after)) {
                    at = q.id;
                    hops++;
                    continue outer;
                }
            }
            bad.add("story chain breaks after " + at);
            break;
        }
        if (hops != main) bad.add("chain length " + hops + " != " + main);

        ServerLevel level = s.getLevel(SaintFrontier.DIM);
        if (level == null) {
            bad.add("Saint Frontier dimension missing");
            return;
        }
        level.getChunk(-9, 7);
        SfNpc n = Ents.NPC.get().create(level);
        n.moveTo(-140.5, 100, 120.5);
        n.setup(Race.ONI, 2, SfNpc.Role.QUEST, "Test Oni", "kuro");
        CompoundTag t = n.saveWithoutId(new CompoundTag());
        SfNpc m = Ents.NPC.get().create(level);
        m.load(t);
        if (m.race() != Race.ONI || m.variant() != 2 || !"kuro".equals(m.talk)) bad.add("npc did not survive saving");
        for (Kind k : Kind.values()) {
            SfMonster mon = Ents.MON.get(k).get().create(level);
            if (mon == null) bad.add("cannot create " + k);
            else if (Math.abs(mon.getMaxHealth() - k.health) > 0.01) bad.add(k + " has wrong health");
        }
        for (Race r : Race.values()) if (dev.saint.entity.Barks.line(r, level.random).isEmpty()) bad.add("no barks for " + r);
    }

    private SelfTest() {
    }
}
