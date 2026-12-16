package com.ninjagomod.world;

import com.ninjagomod.entity.LegoNpcEntity;
import com.ninjagomod.entity.LordGarmadonEntity;
import com.ninjagomod.registry.ModBlocks;
import com.ninjagomod.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

/**
 * Builds crisp, low-overhead Ninjago landmarks and places captive LEGO Ninjas / Lord Garmadon
 * cleanly when players arrive in each realm so the storyline never fails to spawn.
 */
public final class LandmarkBuilder {
    private static final Set<String> BUILT_REALMS = new HashSet<>();

    public static void resetCache() {
        BUILT_REALMS.clear();
    }

    public static void teleportToRealm(ServerPlayer player, ServerLevel targetLevel) {
        BlockPos arrival = new BlockPos(0, 72, 0);
        if (targetLevel.dimension() == NinjagoDimensions.OVERWORLD) {
            BlockPos spawn = targetLevel.getSharedSpawnPos();
            int y = Math.max(66, targetLevel.getHeight() > 0 ? findSafeSurfaceY(targetLevel, spawn.getX(), spawn.getZ()) : 70);
            arrival = new BlockPos(spawn.getX(), y, spawn.getZ());
            ensureMonastery(targetLevel, arrival);
        } else if (targetLevel.dimension() == NinjagoDimensions.UNDERWORLD) {
            ensureUnderworldPrison(targetLevel, arrival);
        } else if (targetLevel.dimension() == NinjagoDimensions.NEVER_REALM) {
            ensureNeverRealmCitadel(targetLevel, arrival);
        } else if (targetLevel.dimension() == NinjagoDimensions.DARK_ISLAND) {
            ensureDarkIslandArena(targetLevel, arrival);
        }

        player.teleportTo(targetLevel, arrival.getX() + 0.5, arrival.getY() + 1.1, arrival.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;
    }

    private static int findSafeSurfaceY(ServerLevel level, int x, int z) {
        for (int y = 140; y >= 55; y--) {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (!state.isAir() && state.isSolid()) {
                return y + 1;
            }
        }
        return 70;
    }

    public static void ensureMonastery(ServerLevel level, BlockPos center) {
        String key = "overworld:" + center.getX() / 64 + ":" + center.getZ() / 64;
        if (BUILT_REALMS.contains(key)) return;
        BUILT_REALMS.add(key);

        buildPlatform(level, center, 8, ModBlocks.JADE_TEMPLE_STONE.get().defaultBlockState());
        clearAbove(level, center, 8, 6);
        buildPagodaCorners(level, center, 7, ModBlocks.PAGODA_ROOF_TILE.get().defaultBlockState(), ModBlocks.NINJAGO_LANTERN.get().defaultBlockState());

        // Spawn Master Wu & 2 Training Dummies
        spawnNpc(level, center.offset(0, 1, -4), LegoNpcEntity.NpcRole.MASTER_WU, "Master Wu");
        spawnNpc(level, center.offset(-4, 1, -3), LegoNpcEntity.NpcRole.TRAINING_DUMMY, "Spinjitzu Training Dummy");
        spawnNpc(level, center.offset(4, 1, -3), LegoNpcEntity.NpcRole.TRAINING_DUMMY, "Spinjitzu Training Dummy");
    }

    public static void ensureUnderworldPrison(ServerLevel level, BlockPos center) {
        if (BUILT_REALMS.contains("underworld")) return;
        BUILT_REALMS.add("underworld");

        buildPlatform(level, center, 11, Blocks.BLACKSTONE.defaultBlockState());
        clearAbove(level, center, 11, 8);
        buildPagodaCorners(level, center, 10, Blocks.NETHER_BRICKS.defaultBlockState(), Blocks.SOUL_LANTERN.defaultBlockState());

        // Captive Kai & Cole + Skulkin guards
        spawnNpc(level, center.offset(-4, 1, -6), LegoNpcEntity.NpcRole.KAI_CAPTIVE, "Kai (Captive)");
        spawnNpc(level, center.offset(4, 1, -6), LegoNpcEntity.NpcRole.COLE_CAPTIVE, "Cole (Captive)");
        for (int i = -1; i <= 1; i += 2) {
            WitherSkeleton skulkin = EntityType.WITHER_SKELETON.create(level);
            if (skulkin != null) {
                skulkin.moveTo(center.getX() + i * 5.0, center.getY() + 1, center.getZ() - 3.0);
                skulkin.setCustomName(Component.literal("Skulkin Warden"));
                level.addFreshEntity(skulkin);
            }
        }
    }

    public static void ensureNeverRealmCitadel(ServerLevel level, BlockPos center) {
        if (BUILT_REALMS.contains("never_realm")) return;
        BUILT_REALMS.add("never_realm");

        buildPlatform(level, center, 11, Blocks.PACKED_ICE.defaultBlockState());
        clearAbove(level, center, 11, 8);
        buildPagodaCorners(level, center, 10, Blocks.BLUE_ICE.defaultBlockState(), Blocks.SEA_LANTERN.defaultBlockState());

        spawnNpc(level, center.offset(0, 1, -7), LegoNpcEntity.NpcRole.ZANE_CAPTIVE, "Zane (Frozen Prison)");
        for (int i = -1; i <= 1; i += 2) {
            Stray guard = EntityType.STRAY.create(level);
            if (guard != null) {
                guard.moveTo(center.getX() + i * 4.5, center.getY() + 1, center.getZ() - 3.5);
                guard.setCustomName(Component.literal("Blizzard Samurai"));
                level.addFreshEntity(guard);
            }
        }
    }

    public static void ensureDarkIslandArena(ServerLevel level, BlockPos center) {
        if (BUILT_REALMS.contains("dark_island")) return;
        BUILT_REALMS.add("dark_island");

        buildPlatform(level, center, 14, ModBlocks.DARK_ISLAND_STONE.get().defaultBlockState());
        clearAbove(level, center, 14, 10);
        buildPagodaCorners(level, center, 13, ModBlocks.REALM_GATE_FRAME.get().defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState());

        // Captive Jay + Lord Garmadon Boss!
        spawnNpc(level, center.offset(-7, 1, -4), LegoNpcEntity.NpcRole.JAY_CAPTIVE, "Jay (Captive)");

        LordGarmadonEntity garmadon = ModEntities.LORD_GARMADON.get().create(level);
        if (garmadon != null) {
            garmadon.moveTo(center.getX() + 0.5, center.getY() + 1.0, center.getZ() - 9.0);
            garmadon.setHomePos(center.offset(0, 1, -9));
            level.addFreshEntity(garmadon);
        }
    }

    public static LegoNpcEntity spawnNpc(ServerLevel level, BlockPos pos, LegoNpcEntity.NpcRole role, String name) {
        LegoNpcEntity npc = ModEntities.LEGO_NPC.get().create(level);
        if (npc != null) {
            npc.setRole(role);
            npc.setCustomName(Component.literal(name));
            npc.setCustomNameVisible(true);
            npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(npc);
        }
        return npc;
    }

    private static void buildPlatform(ServerLevel level, BlockPos center, int radius, BlockState state) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.setBlockAndUpdate(center.offset(dx, 0, dz), state);
            }
        }
    }

    private static void clearAbove(ServerLevel level, BlockPos center, int radius, int height) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dy = 1; dy <= height; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    level.setBlockAndUpdate(center.offset(dx, dy, dz), air);
                }
            }
        }
    }

    private static void buildPagodaCorners(ServerLevel level, BlockPos center, int offset, BlockState pillar, BlockState lantern) {
        int[] signs = {-offset, offset};
        for (int sx : signs) {
            for (int sz : signs) {
                for (int y = 1; y <= 4; y++) {
                    level.setBlockAndUpdate(center.offset(sx, y, sz), pillar);
                }
                level.setBlockAndUpdate(center.offset(sx, 5, sz), lantern);
            }
        }
    }

    private LandmarkBuilder() {}
}
