package dev.saint.story;

import dev.saint.SaintFrontier;
import dev.saint.world.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.LinkedHashMap;
import java.util.Map;

/** Fast-travel points. Kingdoms unlock when you walk in; ruins unlock when you touch their shrine. */
public final class Waypoints {
    public record Wp(String id, String name, double x, double y, double z) {
    }

    public static final Map<String, Wp> ALL = new LinkedHashMap<>();
    public static final double AUTO = -999;

    private static void add(String id, String name, double x, double y, double z) {
        ALL.put(id, new Wp(id, name, x, y, z));
    }

    static {
        add("crater", "Meteor Crater", Sites.CRATER[0] + 16.5, AUTO, Sites.CRATER[1] + 2.5);
        add("capital", "Saint Capital", 0.5, AUTO, 54.5);
        add("docks", "Salty Docks", 0.5, AUTO, Sites.D + 24.5);
        add("peaks", "Didan Peaks", Sites.Region.PEAKS.cx - 16.5, AUTO, 4.5);
        add("forest", "Fairytale Forest", Sites.Region.FOREST.cx + 14.5, AUTO, 6.5);
        add("hell", "Hellscapes", 6.5, AUTO, Sites.Region.HELL.cz + 18.5);
        add("oldhell", "Old Oni Kingdom", Sites.OLD_HELL[0] + 0.5, AUTO, Sites.OLD_HELL[1] + 38.5);
        add("city", "Ancient City", 0.5, Sites.CITY_FLOOR + 1, Sites.ANCIENT_CITY[1] - 54);
        add("observatory", "Skyfallen Observatory", Sites.OBSERVATORY[0] + 0.5, Sites.OBS_Y + 1, Sites.OBSERVATORY[1] + 53);
        add("abyss", "The Abyss Gate", Sites.ABYSS[0] + 0.5, Sites.ABYSS_FLOOR + 1, Sites.ABYSS[1] + 48);
    }

    /** Where in the world a point is, for unlocking and shrine naming. */
    public static String nearest(ServerPlayer p) {
        String best = null;
        double bd = 1e18;
        for (Wp w : ALL.values()) {
            double d = (p.getX() - w.x) * (p.getX() - w.x) + (p.getZ() - w.z) * (p.getZ() - w.z);
            if (d < bd) {
                bd = d;
                best = w.id;
            }
        }
        return best;
    }

    public static void unlock(ServerPlayer p, String id, boolean announce) {
        if (Journal.waypoint(p, id)) return;
        Journal.setWaypoint(p, id);
        if (announce) dev.saint.net.Net.toast(p, "Waypoint unlocked", ALL.get(id).name, 2);
    }

    /** a spot a person can stand at, near the given point */
    public static BlockPos safe(ServerLevel level, double x, double y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        level.getChunk(bx >> 4, bz >> 4);
        if (y == AUTO) {
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            return new BlockPos(bx, h, bz);
        }
        int by = (int) Math.floor(y);
        for (int dy = 0; dy <= 8; dy++) {
            for (int s : new int[]{1, -1}) {
                BlockPos c = new BlockPos(bx, by + dy * s, bz);
                if (level.getBlockState(c).isAir() && level.getBlockState(c.above()).isAir() && level.getBlockState(c.below()).blocksMotion()) return c;
            }
        }
        return new BlockPos(bx, by, bz);
    }

    public static void teleport(ServerPlayer p, Wp w) {
        ServerLevel level = p.server.getLevel(SaintFrontier.DIM);
        if (level == null) return;
        BlockPos at = safe(level, w.x, w.y, w.z);
        p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), 0);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.05);
        dev.saint.net.Net.toast(p, w.name, "Fast travel", 2);
    }

    private Waypoints() {
    }
}
