package com.webslinger.server;

import com.webslinger.network.ModNetwork;
import com.webslinger.network.SwingSyncPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side record of who is swinging. Movement itself is client-authoritative (like vanilla
 * walking); the server only needs this to (a) cancel fall damage, (b) sync the web line to other
 * players and (c) validate that the player still owns web shooters.
 */
public final class SwingTracker {
    private SwingTracker() {}

    private static final Map<UUID, Vec3> ANCHORS = new HashMap<>();
    /** Game-time until which the player is protected from fall damage (after release / zip). */
    private static final Map<UUID, Long> GRACE = new HashMap<>();
    private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();

    public static boolean isSwinging(Player p) { return ANCHORS.containsKey(p.getUUID()); }

    public static boolean isProtected(Player p) {
        if (ANCHORS.containsKey(p.getUUID())) return true;
        Long until = GRACE.get(p.getUUID());
        return until != null && p.level().getGameTime() < until;
    }

    public static void grace(ServerPlayer p, int ticks) {
        GRACE.put(p.getUUID(), p.level().getGameTime() + ticks);
    }

    public static void start(ServerPlayer p, Vec3 anchor) {
        ANCHORS.put(p.getUUID(), anchor);
        broadcast(p, true, anchor);
    }

    public static void stop(ServerPlayer p, int graceTicks) {
        if (ANCHORS.remove(p.getUUID()) != null) {
            broadcast(p, false, Vec3.ZERO);
        }
        if (graceTicks > 0) grace(p, graceTicks);
    }

    public static void clear(ServerPlayer p) {
        ANCHORS.remove(p.getUUID());
        GRACE.remove(p.getUUID());
        COOLDOWNS.remove(p.getUUID());
    }

    private static void broadcast(ServerPlayer p, boolean active, Vec3 a) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new SwingSyncPacket(p.getId(), active, a.x, a.y, a.z));
    }

    /** @return true (and starts the cooldown) if the ability is ready. */
    public static boolean tryUse(ServerPlayer p, int ability, int cooldownTicks) {
        long now = p.level().getGameTime();
        long[] cd = COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new long[4]);
        if (now < cd[ability]) return false;
        cd[ability] = now + cooldownTicks;
        return true;
    }
}
