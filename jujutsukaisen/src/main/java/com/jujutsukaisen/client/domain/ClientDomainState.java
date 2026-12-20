package com.jujutsukaisen.client.domain;

import com.jujutsukaisen.domain.DomainMath;
import com.jujutsukaisen.network.packet.DomainSyncS2CPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side mirror of active Domain Expansions and smooth interior atmosphere blend factor.
 */
public final class ClientDomainState {
    public static final class ClientDomain {
        public final int ownerId;
        public final DomainMath.DomainType type;
        public final Vec3 center;
        public final float radius;
        public int elapsedTicks;
        public final int maxTicks;
        public boolean clashing;
        public int clashPartnerId;
        public float clashBalance;

        public ClientDomain(DomainSyncS2CPacket pkt) {
            this.ownerId = pkt.getOwnerId();
            this.type = DomainMath.DomainType.byId(pkt.getDomainTypeId());
            this.center = new Vec3(pkt.getCenterX(), pkt.getCenterY(), pkt.getCenterZ());
            this.radius = pkt.getRadius();
            this.elapsedTicks = pkt.getElapsedTicks();
            this.maxTicks = Math.max(1, pkt.getMaxTicks());
            this.clashing = pkt.isClashing();
            this.clashPartnerId = pkt.getClashPartnerId();
            this.clashBalance = pkt.getClashBalance();
        }
    }

    private static final Map<Integer, ClientDomain> DOMAINS = new ConcurrentHashMap<>();
    private static float interiorBlend = 0.0F;
    private static DomainMath.DomainType activeInteriorType = DomainMath.DomainType.NONE;
    private static boolean anyLocalClash = false;

    public static void applyPacket(DomainSyncS2CPacket pkt) {
        if (pkt.isRemove()) {
            DOMAINS.remove(pkt.getOwnerId());
            return;
        }
        DOMAINS.put(pkt.getOwnerId(), new ClientDomain(pkt));
    }

    public static void tick(Vec3 cameraPos) {
        for (ClientDomain d : DOMAINS.values()) {
            d.elapsedTicks++;
        }
        DOMAINS.entrySet().removeIf(e -> e.getValue().elapsedTicks > e.getValue().maxTicks + 40);

        ClientDomain enclosing = getEnclosingDomain(cameraPos);
        boolean clash = false;
        if (enclosing != null) {
            activeInteriorType = enclosing.type;
            clash = enclosing.clashing;
            interiorBlend = Mth.lerp(0.14F, interiorBlend, 1.0F);
        } else {
            interiorBlend = Mth.lerp(0.12F, interiorBlend, 0.0F);
            if (interiorBlend < 0.01F) {
                interiorBlend = 0.0F;
                activeInteriorType = DomainMath.DomainType.NONE;
            }
        }
        anyLocalClash = clash;
    }

    public static ClientDomain getEnclosingDomain(Vec3 pos) {
        if (pos == null || DOMAINS.isEmpty()) {
            return null;
        }
        ClientDomain best = null;
        double bestDistSqr = Double.MAX_VALUE;
        for (ClientDomain d : DOMAINS.values()) {
            double expand = DomainMath.expansionProgress(d.elapsedTicks, DomainMath.DEFAULT_EXPAND_TICKS);
            double effectiveRadius = d.radius * Math.max(0.25, expand);
            if (DomainMath.isInsideDomain(pos.x, pos.y, pos.z, d.center.x, d.center.y, d.center.z, effectiveRadius)) {
                double distSqr = pos.distanceToSqr(d.center);
                if (distSqr < bestDistSqr) {
                    bestDistSqr = distSqr;
                    best = d;
                }
            }
        }
        return best;
    }

    public static Collection<ClientDomain> getAll() {
        return DOMAINS.values();
    }

    public static ClientDomain getByOwnerId(int ownerId) {
        return DOMAINS.get(ownerId);
    }

    public static float getInteriorBlend() {
        return interiorBlend;
    }

    public static DomainMath.DomainType getActiveInteriorType() {
        return activeInteriorType;
    }

    public static boolean isLocalClashActive() {
        return anyLocalClash;
    }

    public static void clear() {
        DOMAINS.clear();
        interiorBlend = 0.0F;
        activeInteriorType = DomainMath.DomainType.NONE;
        anyLocalClash = false;
    }

    private ClientDomainState() {}
}
