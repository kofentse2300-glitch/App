package com.jujutsukaisen.client.render;

import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Client-side pool of active procedural 3D VFX bursts (lightning arcs, Black Flash spatial cracks,
 * shockwave rings, and tapered slash ribbons).
 */
public final class VfxBurstManager {
    private static final int MAX_ACTIVE_BURSTS = 160;
    private static final List<VfxBurst> ACTIVE = new ArrayList<>();

    public static final class VfxBurst {
        public final VfxBurstS2CPacket.BurstType type;
        public final Vec3 origin;
        public final Vec3 vector;
        public final float scale;
        public final int maxTicks;
        public final int primaryColor;
        public final int coreColor;
        public final long seed;
        public int ageTicks;

        public VfxBurst(VfxBurstS2CPacket.BurstType type, Vec3 origin, Vec3 vector,
                        float scale, int maxTicks, int primaryColor, int coreColor, long seed) {
            this.type = type;
            this.origin = origin;
            this.vector = vector;
            this.scale = scale;
            this.maxTicks = Math.max(1, maxTicks);
            this.primaryColor = primaryColor;
            this.coreColor = coreColor;
            this.seed = seed;
            this.ageTicks = 0;
        }

        public float progress(float partialTick) {
            return Math.max(0.0F, Math.min(1.0F, (ageTicks + partialTick) / maxTicks));
        }
    }

    public static void addBurst(VfxBurstS2CPacket packet) {
        if (ACTIVE.size() >= MAX_ACTIVE_BURSTS) {
            ACTIVE.remove(0);
        }
        long seed = Double.doubleToLongBits(packet.getX() * 31.7 + packet.getY() * 17.3 + packet.getZ())
                ^ System.nanoTime();
        ACTIVE.add(new VfxBurst(
                packet.getType(),
                new Vec3(packet.getX(), packet.getY(), packet.getZ()),
                new Vec3(packet.getDx(), packet.getDy(), packet.getDz()),
                packet.getScale(),
                packet.getDurationTicks(),
                packet.getPrimaryColor(),
                packet.getCoreColor(),
                seed
        ));
    }

    public static void tick() {
        Iterator<VfxBurst> it = ACTIVE.iterator();
        while (it.hasNext()) {
            VfxBurst burst = it.next();
            burst.ageTicks++;
            if (burst.ageTicks >= burst.maxTicks) {
                it.remove();
            }
        }
    }

    public static List<VfxBurst> getActive() {
        return ACTIVE;
    }

    public static void clear() {
        ACTIVE.clear();
    }

    private VfxBurstManager() {}
}
