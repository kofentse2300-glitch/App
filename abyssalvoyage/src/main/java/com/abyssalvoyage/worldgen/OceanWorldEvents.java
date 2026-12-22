package com.abyssalvoyage.worldgen;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.core.IslandGeneratorMath;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.entity.AbyssalMantaEntity;
import com.abyssalvoyage.entity.GiantPiranhaEntity;
import com.abyssalvoyage.entity.KrakenTentacleEntity;
import com.abyssalvoyage.entity.MegalodonEntity;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.WeatherSyncPacket;
import com.abyssalvoyage.registry.ModEntities;
import com.abyssalvoyage.registry.ModItems;
import com.abyssalvoyage.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class OceanWorldEvents {
    private static OceanWeatherEngine.WeatherState currentWeather = defaultWeather(0L);
    private static boolean tsunamiForced = false;

    private OceanWorldEvents() {}

    public static OceanWeatherEngine.WeatherState getCurrentWeather() {
        return currentWeather;
    }

    public static void setCustomWind(double strength, double angleDeg, long gameTime) {
        currentWeather = new OceanWeatherEngine.WeatherState(
                gameTime,
                Math.toRadians(angleDeg),
                strength,
                Math.max(0.3, strength * 1.15),
                OceanWeatherEngine.phaseAtTick(gameTime),
                currentWeather.tsunamiActive,
                currentWeather.tsunamiOriginX,
                currentWeather.tsunamiOriginZ,
                currentWeather.tsunamiDirX,
                currentWeather.tsunamiDirZ,
                currentWeather.tsunamiStartTick,
                currentWeather.tsunamiHeight,
                currentWeather.tsunamiDurationTicks
        );
    }

    public static void triggerTsunami(ServerLevel level, double originX, double originZ, double dirX, double dirZ, double height) {
        long now = level.getGameTime();
        currentWeather = new OceanWeatherEngine.WeatherState(
                now,
                Math.atan2(dirZ, dirX),
                1.45,
                2.25,
                OceanWeatherEngine.WeatherPhase.SQUALL,
                true,
                originX,
                originZ,
                dirX,
                dirZ,
                now,
                height,
                720
        );
        tsunamiForced = true;
        ModNetwork.sendToAll(new WeatherSyncPacket(currentWeather));
        for (ServerPlayer p : level.players()) {
            p.displayClientMessage(Component.literal("§c§l⚠ TSUNAMI WARNING §r§e— A towering wave front is approaching!"), false);
            level.playSound(null, p.blockPosition(), ModSounds.TSUNAMI_HORN.get(), SoundSource.WEATHER, 1.5f, 0.72f);
        }
    }

    private static OceanWeatherEngine.WeatherState defaultWeather(long time) {
        OceanWeatherEngine.WeatherPhase phase = OceanWeatherEngine.phaseAtTick(time);
        return new OceanWeatherEngine.WeatherState(
                time,
                OceanWeatherEngine.smoothWindAngle(time),
                phase.windStrength,
                phase.waveAmplitude,
                phase,
                false,
                0, 0, 1, 0, 0, 0, 600
        );
    }

    @SubscribeEvent
    public static void onCreateSpawnPosition(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel serverLevel
                && serverLevel.getChunkSource().getGenerator() instanceof OceanWorldChunkGenerator) {
            BlockPos spawn = new BlockPos(0, IslandGeneratorMath.spawnSurfaceY(), 0);
            event.getSettings().setSpawn(spawn, 0.0f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) {
        ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null || !(overworld.getChunkSource().getGenerator() instanceof OceanWorldChunkGenerator)) return;
        BlockPos spawn = overworld.getSharedSpawnPos();
        if (Math.abs(spawn.getX()) > 48 || Math.abs(spawn.getZ()) > 48) {
            overworld.setDefaultSpawnPos(new BlockPos(0, IslandGeneratorMath.spawnSurfaceY(), 0), 0.0f);
            AbyssalVoyageMod.LOGGER.info("Moved world spawn onto the starter island");
        }
    }

    public static void teleportToIsland(ServerPlayer player) {
        player.teleportTo(player.serverLevel(), 0.5, IslandGeneratorMath.spawnSurfaceY(), 0.5, 0.0f, 0.0f);
        player.fallDistance = 0.0f;
    }

    public static void giveStarterKit(ServerPlayer player) {
        player.getInventory().add(new ItemStack(ModItems.SHIPWRIGHT_WRENCH.get()));
        player.getInventory().add(new ItemStack(ModItems.DEEPSEA_ROD.get()));
        player.getInventory().add(new ItemStack(ModItems.TRANQ_SHOTGUN.get()));
        player.getInventory().add(new ItemStack(ModItems.TRANQ_SNIPER.get()));
        player.getInventory().add(new ItemStack(ModItems.HARPOON_GUN.get()));
        player.getInventory().add(new ItemStack(ModItems.TRANQ_DART.get(), 32));
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag pers = player.getPersistentData();
        CompoundTag modData = pers.getCompound(Player.PERSISTED_NBT_TAG);
        boolean oceanWorld = player.serverLevel().getChunkSource().getGenerator() instanceof OceanWorldChunkGenerator;
        if (oceanWorld && !modData.getBoolean("abyssalvoyage_island_v2")) {
            modData.putBoolean("abyssalvoyage_island_v2", true);
            pers.put(Player.PERSISTED_NBT_TAG, modData);
            teleportToIsland(player);
        }
        if (!modData.getBoolean("abyssalvoyage_kit_v2")) {
            modData.putBoolean("abyssalvoyage_kit_v2", true);
            pers.put(Player.PERSISTED_NBT_TAG, modData);
            giveStarterKit(player);
            player.displayClientMessage(Component.literal("§bWelcome to Abyssal Voyage! §7Chop the 3 oak trees, build a boat, then right-click it with the §fShipwright Wrench§7."), false);
        }
        ModNetwork.sendToPlayer(new WeatherSyncPacket(currentWeather), player);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;

        long now = level.getGameTime();
        if (now % 20L == 0L) {
            boolean keepTsunami = currentWeather.isTsunamiLive(now);
            if (!keepTsunami) {
                tsunamiForced = false;
            }
            OceanWeatherEngine.WeatherPhase phase = keepTsunami
                    ? OceanWeatherEngine.WeatherPhase.SQUALL
                    : OceanWeatherEngine.phaseAtTick(now);
            double angle = keepTsunami ? currentWeather.windAngleRad : OceanWeatherEngine.smoothWindAngle(now);
            double wind = keepTsunami ? 1.45 : phase.windStrength + Math.sin(now * 0.0023) * 0.12;
            double wave = keepTsunami ? 2.25 : phase.waveAmplitude + Math.cos(now * 0.0019) * 0.10;

            currentWeather = new OceanWeatherEngine.WeatherState(
                    now,
                    angle,
                    wind,
                    wave,
                    phase,
                    keepTsunami,
                    currentWeather.tsunamiOriginX,
                    currentWeather.tsunamiOriginZ,
                    currentWeather.tsunamiDirX,
                    currentWeather.tsunamiDirZ,
                    currentWeather.tsunamiStartTick,
                    currentWeather.tsunamiHeight,
                    currentWeather.tsunamiDurationTicks
            );

            // Periodic natural tsunami during Abyssal Squalls (~once every 12 minutes in deep ocean worlds)
            if (!tsunamiForced && !keepTsunami && phase == OceanWeatherEngine.WeatherPhase.SQUALL
                    && now > 6000L && level.random.nextInt(320) == 0 && !level.players().isEmpty()) {
                ServerPlayer target = level.players().get(level.random.nextInt(level.players().size()));
                double a = level.random.nextDouble() * Math.PI * 2.0;
                double dx = Math.cos(a);
                double dz = Math.sin(a);
                triggerTsunami(level, target.getX() - dx * 150.0, target.getZ() - dz * 150.0, dx, dz, 11.0 + level.random.nextDouble() * 5.0);
            }

            ModNetwork.sendToAll(new WeatherSyncPacket(currentWeather));
        }

        // Population director: keeps the deep sea alive around every player
        if (now % 40L == 0L) {
            AbyssalDirector.tick(level);
        }
    }
}
