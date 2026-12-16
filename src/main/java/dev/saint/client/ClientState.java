package dev.saint.client;

import dev.saint.net.Net;
import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;
import java.util.List;

/** What the client knows about the story. */
public final class ClientState {
    public static List<Net.QLine> lines = List.of();
    public static String tracked = "";
    public static final ArrayDeque<Net.Toast> QUEUE = new ArrayDeque<>();
    public static Net.Toast showing;
    public static int showTick;
    public static final int TOAST_TIME = 110;

    public static void dialogue(Net.Dialogue d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DialogueScreen s) s.update(d);
        else mc.setScreen(new DialogueScreen(d));
    }

    public static void closeDialogue() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DialogueScreen) mc.setScreen(null);
    }

    public static void quests(Net.Quests q) {
        lines = q.lines();
        tracked = q.tracked();
    }

    public static void toast(Net.Toast t) {
        QUEUE.add(t);
    }

    public static Net.QLine trackedLine() {
        for (Net.QLine l : lines) if (l.id().equals(tracked) && l.status() == 1) return l;
        return null;
    }

    public static void tick() {
        if (showing != null) {
            if (++showTick > TOAST_TIME) showing = null;
        } else if (!QUEUE.isEmpty()) {
            showing = QUEUE.poll();
            showTick = 0;
        }
    }

    private ClientState() {
    }
}
