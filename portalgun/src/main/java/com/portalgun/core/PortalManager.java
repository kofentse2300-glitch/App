package com.portalgun.core;

import com.portalgun.PortalGunMod;
import com.portalgun.network.ModNetwork;
import com.portalgun.network.S2CPortalFizzlePacket;
import com.portalgun.network.S2CSyncPortalsPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authoritative portal registry & world persistence per dimension, plus a fast
 * O(1) snapshot cache shared safely (by side) with the collision-carving mixin.
 */
@Mod.EventBusSubscriber(modid = PortalGunMod.MOD_ID)
public final class PortalManager {
    private static final String DATA_NAME = "portalgun_portals";
    private static final TicketType<ChunkPos> PORTAL_TICKET =
        TicketType.create("portalgun_anchor", Comparator.comparingLong(ChunkPos::toLong));

    private static final Map<ResourceKey<Level>, List<PortalData>> SERVER_CACHE = new ConcurrentHashMap<>();
    private static volatile List<PortalData> CLIENT_CACHE = Collections.emptyList();
    private static final Map<ResourceKey<Level>, Map<ChunkPos, Integer>> TICKET_COUNTS = new ConcurrentHashMap<>();

    private PortalManager() {}

    // --- Side-safe fast lookup (used by mixins & physics without importing client classes) ---

    public static void setClientPortals(List<PortalData> portals) {
        CLIENT_CACHE = portals.isEmpty()
            ? Collections.emptyList()
            : Collections.unmodifiableList(new ArrayList<>(portals));
    }

    public static boolean hasAnyPortals(Level level) {
        if (level.isClientSide) {
            return !CLIENT_CACHE.isEmpty();
        }
        List<PortalData> list = SERVER_CACHE.get(level.dimension());
        return list != null && !list.isEmpty();
    }

    public static List<PortalData> getPortals(Level level) {
        if (level.isClientSide) {
            return CLIENT_CACHE;
        }
        List<PortalData> list = SERVER_CACHE.get(level.dimension());
        return list == null ? Collections.emptyList() : list;
    }

    @Nullable
    public static PortalData findPartner(Level level, PortalData portal) {
        for (PortalData other : getPortals(level)) {
            if (other.getOwnerId().equals(portal.getOwnerId())
                && other.getColor() == portal.getColor().opposite()) {
                return other;
            }
        }
        return null;
    }

    @Nullable
    public static PortalData findById(Level level, UUID portalId) {
        for (PortalData p : getPortals(level)) {
            if (p.getId().equals(portalId)) return p;
        }
        return null;
    }

    // --- Server mutations ---

    private static PortalSavedData getData(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            PortalSavedData::load, PortalSavedData::new, DATA_NAME
        );
    }

    @Nullable
    public static PortalData getOwned(ServerLevel level, UUID ownerId, PortalColor color) {
        return getData(level).get(ownerId, color);
    }

    public static void placePortal(ServerLevel level, PortalData portal) {
        PortalSavedData data = getData(level);
        PortalData previous = data.put(portal);
        if (previous != null) {
            releaseTicket(level, previous);
            ModNetwork.CHANNEL.send(
                PacketDistributor.DIMENSION.with(level::dimension),
                new S2CPortalFizzlePacket(previous.getCenter(), previous.getNormalVec(), previous.getColor(), true)
            );
        }
        acquireTicket(level, portal);
        data.setDirty();
        refreshCacheAndSync(level, data);
    }

    /** Clears both blue and orange portals owned by ownerId in this dimension. Returns count removed. */
    public static int clearOwned(ServerLevel level, UUID ownerId) {
        PortalSavedData data = getData(level);
        int removed = 0;
        for (PortalColor color : PortalColor.values()) {
            PortalData old = data.remove(ownerId, color);
            if (old != null) {
                removed++;
                releaseTicket(level, old);
                ModNetwork.CHANNEL.send(
                    PacketDistributor.DIMENSION.with(level::dimension),
                    new S2CPortalFizzlePacket(old.getCenter(), old.getNormalVec(), old.getColor(), true)
                );
            }
        }
        if (removed > 0) {
            data.setDirty();
            refreshCacheAndSync(level, data);
        }
        return removed;
    }

    public static void removePortal(ServerLevel level, PortalData portal) {
        PortalSavedData data = getData(level);
        PortalData existing = data.get(portal.getOwnerId(), portal.getColor());
        if (existing != null && existing.getId().equals(portal.getId())) {
            data.remove(portal.getOwnerId(), portal.getColor());
            releaseTicket(level, existing);
            data.setDirty();
            refreshCacheAndSync(level, data);
            ModNetwork.CHANNEL.send(
                PacketDistributor.DIMENSION.with(level::dimension),
                new S2CPortalFizzlePacket(existing.getCenter(), existing.getNormalVec(), existing.getColor(), true)
            );
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<PortalData> list = getData(level).snapshot();
        SERVER_CACHE.put(level.dimension(), list);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new S2CSyncPortalsPacket(list));
    }

    private static void refreshCacheAndSync(ServerLevel level, PortalSavedData data) {
        List<PortalData> snap = data.snapshot();
        SERVER_CACHE.put(level.dimension(), snap);
        ModNetwork.CHANNEL.send(
            PacketDistributor.DIMENSION.with(level::dimension),
            new S2CSyncPortalsPacket(snap)
        );
    }

    private static void acquireTicket(ServerLevel level, PortalData portal) {
        ChunkPos cp = new ChunkPos(BlockPos.containing(portal.getCenter()));
        Map<ChunkPos, Integer> counts = TICKET_COUNTS.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        int next = counts.getOrDefault(cp, 0) + 1;
        counts.put(cp, next);
        if (next == 1) {
            level.getChunkSource().addRegionTicket(PORTAL_TICKET, cp, 2, cp);
        }
    }

    private static void releaseTicket(ServerLevel level, PortalData portal) {
        ChunkPos cp = new ChunkPos(BlockPos.containing(portal.getCenter()));
        Map<ChunkPos, Integer> counts = TICKET_COUNTS.get(level.dimension());
        if (counts == null) return;
        int prev = counts.getOrDefault(cp, 0);
        if (prev <= 1) {
            counts.remove(cp);
            if (prev == 1) {
                level.getChunkSource().removeRegionTicket(PORTAL_TICKET, cp, 2, cp);
            }
        } else {
            counts.put(cp, prev - 1);
        }
    }

    // --- Forge lifecycle events ---

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PortalSavedData data = getData(level);
            List<PortalData> snap = data.snapshot();
            SERVER_CACHE.put(level.dimension(), snap);
            for (PortalData p : snap) {
                acquireTicket(level, p);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            SERVER_CACHE.remove(level.dimension());
            TICKET_COUNTS.remove(level.dimension());
        } else if (event.getLevel() instanceof Level l && l.isClientSide) {
            CLIENT_CACHE = Collections.emptyList();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        SERVER_CACHE.clear();
        TICKET_COUNTS.clear();
        PortalPhysics.clearAllState();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncToPlayer(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncToPlayer(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            syncToPlayer(sp);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel level)) return;
        List<PortalData> portals = getPortals(level);
        if (portals.isEmpty()) return;

        // Every 5 ticks verify backing blocks are intact (mining/exploding collapses the portal)
        if ((level.getGameTime() % 5L) == 0L) {
            List<PortalData> broken = null;
            for (PortalData p : portals) {
                if (!PortalPlacement.isStillSupported(level, p)) {
                    if (broken == null) broken = new ArrayList<>();
                    broken.add(p);
                }
            }
            if (broken != null) {
                for (PortalData b : broken) {
                    removePortal(level, b);
                }
                portals = getPortals(level);
            }
        }

        PortalPhysics.tickServerLevel(level, portals);
    }

    private static final class PortalSavedData extends SavedData {
        private final Map<String, PortalData> byKey = new HashMap<>();

        private static String key(UUID owner, PortalColor color) {
            return owner.toString() + ":" + color.id;
        }

        @Nullable
        PortalData get(UUID owner, PortalColor color) {
            return byKey.get(key(owner, color));
        }

        @Nullable
        PortalData put(PortalData portal) {
            return byKey.put(key(portal.getOwnerId(), portal.getColor()), portal);
        }

        @Nullable
        PortalData remove(UUID owner, PortalColor color) {
            return byKey.remove(key(owner, color));
        }

        List<PortalData> snapshot() {
            return byKey.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(byKey.values()));
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (PortalData p : byKey.values()) {
                list.add(p.save());
            }
            tag.put("Portals", list);
            return tag;
        }

        static PortalSavedData load(CompoundTag tag) {
            PortalSavedData data = new PortalSavedData();
            ListTag list = tag.getList("Portals", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                try {
                    PortalData p = PortalData.load(list.getCompound(i));
                    data.put(p);
                } catch (Exception e) {
                    PortalGunMod.LOGGER.warn("Skipping corrupt saved portal entry: {}", e.getMessage());
                }
            }
            return data;
        }
    }
}
