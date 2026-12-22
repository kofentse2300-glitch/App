package com.abyssalvoyage.worldgen;

import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.entity.AbyssalMantaEntity;
import com.abyssalvoyage.entity.AbyssalSwimmer;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.entity.GiantPiranhaEntity;
import com.abyssalvoyage.entity.KrakenEntity;
import com.abyssalvoyage.entity.MegalodonEntity;
import com.abyssalvoyage.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Keeps sea creatures around players. Creatures are persistent, so this is the only thing that
 * spawns and removes them: new ones appear 38-72 blocks away in deep water, and ones with no player
 * within 220 blocks are removed.
 */
public final class AbyssalDirector {
    private static final int CULL_DISTANCE = 220;

    private AbyssalDirector() {}

    /** No hunting this close to the starting island, or during a new player's first five minutes. */
    public static final double SAFE_RADIUS = 128;

    public static boolean isSafe(ServerPlayer p) {
        return Math.hypot(p.getX(), p.getZ()) < SAFE_RADIUS
                || p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)) < 6000;
    }

    public static void tick(ServerLevel level) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;

        // cull creatures nobody is near
        for (Entity e : level.getAllEntities()) {
            if (!(e instanceof AbyssalSwimmer) && !(e instanceof com.abyssalvoyage.entity.KrakenTentacleEntity)) continue;
            boolean near = false;
            for (ServerPlayer p : players) {
                if (p.distanceToSqr(e) < (double) CULL_DISTANCE * CULL_DISTANCE) { near = true; break; }
            }
            // hunters that wander into the island waters are removed
            boolean hunter = !(e instanceof AbyssalMantaEntity);
            boolean atIsland = hunter && Math.hypot(e.getX(), e.getZ()) < SAFE_RADIUS - 24
                    && !(e instanceof AbyssalSwimmer s && s.getSedation() > 0);
            if (!near || atIsland) e.discard();
        }

        for (ServerPlayer p : players) {
            if (p.isSpectator() || !p.isAlive()) continue;
            double fromIsland = Math.hypot(p.getX(), p.getZ());
            boolean onShip = p.getVehicle() instanceof CustomShipEntity
                    || !level.getEntitiesOfClass(CustomShipEntity.class, p.getBoundingBox().inflate(8)).isEmpty();
            if (isSafe(p)) continue;

            var box = p.getBoundingBox().inflate(130.0);
            int krakens = level.getEntitiesOfClass(KrakenEntity.class, box).size();
            int megs = level.getEntitiesOfClass(MegalodonEntity.class, box).size();
            int pirs = level.getEntitiesOfClass(GiantPiranhaEntity.class, box).size();
            int mantas = level.getEntitiesOfClass(AbyssalMantaEntity.class, box).size();

            OceanWeatherEngine.WeatherPhase phase = OceanWorldEvents.getCurrentWeather().phase;
            boolean rough = phase == OceanWeatherEngine.WeatherPhase.GALE || phase == OceanWeatherEngine.WeatherPhase.SQUALL;
            int maxMegs = rough ? 2 : 1;
            int maxPir = onShip ? 3 : 2;

            if (mantas < 2 && level.random.nextFloat() < 0.35f) { spawn(level, p, ModEntities.ABYSSAL_MANTA.get(), 1, 20); continue; }
            if (krakens < 1 && fromIsland > 110 && level.random.nextFloat() < (onShip ? 0.22f : 0.08f)) { spawn(level, p, ModEntities.KRAKEN.get(), 1, 34); continue; }
            if (megs < maxMegs && level.random.nextFloat() < (onShip ? 0.08f : 0.04f)) { spawn(level, p, ModEntities.MEGALODON.get(), 1, 14); continue; }
            if (pirs < maxPir && level.random.nextFloat() < (onShip ? 0.10f : 0.05f)) {
                int pack = 2 + level.random.nextInt(2);
                spawn(level, p, ModEntities.GIANT_PIRANHA.get(), pack, 10);
            }
        }
    }

    /** Spawns count creatures at a random deep-water spot 38-72 blocks from the player. */
    public static boolean spawn(ServerLevel level, ServerPlayer p, EntityType<? extends Mob> type, int count, double depthBelowSurface) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double ang = level.random.nextDouble() * Math.PI * 2;
            double dist = 38 + level.random.nextDouble() * 34;
            double x = p.getX() + Math.cos(ang) * dist, z = p.getZ() + Math.sin(ang) * dist;
            int bx = Mth.floor(x), bz = Mth.floor(z);
            if (!level.hasChunk(bx >> 4, bz >> 4)) continue;
            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, bx, bz);
            double surface = OceanWeatherEngine.SEA_LEVEL;
            double waterDepth = surface - floor;
            if (waterDepth < depthBelowSurface + 6) continue;
            double y = Math.max(floor + 4, surface - depthBelowSurface - level.random.nextInt(8));
            if (!level.getBlockState(new BlockPos(bx, (int) y, bz)).getFluidState().isSource()
                    && level.getBlockState(new BlockPos(bx, (int) y, bz)).getFluidState().isEmpty()) continue;
            for (int i = 0; i < count; i++) {
                Mob m = type.create(level);
                if (m == null) return false;
                m.moveTo(x + level.random.nextGaussian() * 3, y + level.random.nextGaussian(), z + level.random.nextGaussian() * 3,
                        level.random.nextFloat() * 360f, 0f);
                m.setPersistenceRequired();
                level.addFreshEntity(m);
            }
            return true;
        }
        return false;
    }
}
