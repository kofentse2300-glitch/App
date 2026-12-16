package com.wingmod.common;

import com.wingmod.network.ModNetwork;
import com.wingmod.network.SyncPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side record of every player's glider / parkour state, relayed to the other clients. */
public final class ServerState {
    public static final class Data {
        public boolean deployed;
        public boolean gliding;
        public int parkour;
        public int dir;
        public int flapSeq;
        public int protect;
    }

    private static final Map<UUID, Data> MAP = new HashMap<>();

    private ServerState() {
    }

    public static Data get(ServerPlayer p) {
        return MAP.computeIfAbsent(p.getUUID(), k -> new Data());
    }

    public static void remove(UUID id) {
        MAP.remove(id);
    }

    public static void clear() {
        MAP.clear();
    }

    public static void setDeployed(ServerPlayer p, boolean now) {
        Data d = get(p);
        d.deployed = now;
        if (!now) {
            d.gliding = false;
        }
        broadcast(p);
    }

    public static SyncPacket packetFor(ServerPlayer p) {
        Data d = get(p);
        return new SyncPacket(p.getId(), d.deployed, d.gliding, d.parkour, d.dir, d.flapSeq);
    }

    public static void broadcast(ServerPlayer p) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), packetFor(p));
    }
}
