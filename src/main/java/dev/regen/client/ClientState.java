package dev.regen.client;

import dev.regen.Body;
import dev.regen.net.Net;

import java.util.HashMap;
import java.util.Map;

/** What this computer knows about each player's body. */
public final class ClientState {
    private static final Map<Integer, Body> BODIES = new HashMap<>();

    public static void receive(Net.Sync m) {
        Body old = BODIES.put(m.entity(), m.body());
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level != null && !(old == null ? "" : old.host).equals(m.body().host)) {
            var e = level.getEntity(m.entity());
            if (e != null) e.refreshDimensions();
        }
    }

    public static Body get(int entity) {
        return BODIES.get(entity);
    }

    static void clear() {
        BODIES.clear();
    }
}
