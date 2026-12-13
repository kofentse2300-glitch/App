package com.webslinger.client;

import com.webslinger.network.SwingSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Client-side view of who is swinging where (other players, synced from the server). */
public final class ClientSwingData {
    private ClientSwingData() {}

    private static final Map<Integer, Vec3> OTHERS = new HashMap<>();

    public static void onSync(SwingSyncPacket m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && m.entityId() == mc.player.getId()) {
            // The server revoked our swing (e.g. shooters dropped). Our own start/stop echoes are ignored.
            if (!m.active()) ClientSwingHandler.forceStopFromServer();
            return;
        }
        if (m.active()) OTHERS.put(m.entityId(), new Vec3(m.x(), m.y(), m.z()));
        else OTHERS.remove(m.entityId());
    }

    public static Map<Integer, Vec3> others() { return OTHERS; }

    public static void clear() { OTHERS.clear(); }

    /** The anchor this entity is swinging from, or null. */
    public static Vec3 anchorFor(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player) return ClientSwingHandler.isSwinging() ? ClientSwingHandler.anchor() : null;
        return OTHERS.get(e.getId());
    }
}
