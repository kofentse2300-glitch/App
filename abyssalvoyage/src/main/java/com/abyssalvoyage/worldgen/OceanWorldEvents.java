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
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag pers = player.getPersistentData();
        CompoundTag modData = pers.getCompound(Player.PERSISTED_NBT_TAG);
        if (!modData.getBoolean("abyssalvoyage_starter_given")) {
            modData.putBoolean("abyssalvoyage_starter_given", true);
            pers.put(Player.PERSISTED_NBT_TAG, modData);

            // Force spawn onto the dry center of the 3-tree starter island on Abyssal Voyage ocean worlds
            if (player.serverLevel().getChunkSource().getGenerator() instanceof OceanWorldChunkGenerator) {
                player.teleportTo(0.5, IslandGeneratorMath.spawnSurfaceY(), 0.5);
            }
            // Give the core survival expedition tools so players can immediately test ships, fishing & hunting
            player.getInventory().add(new ItemStack(ModItems.SHIPWRIGHT_WRENCH.get()));
            player.getInventory().add(new ItemStack(ModItems.DEEPSEA_ROD.get()));
            player.getInventory().add(new ItemStack(ModItems.STEERING_WHEEL_ITEM.get()));
            player.getInventory().add(new ItemStack(ModItems.TRANQ_DART.get(), 16));
            player.displayClientMessage(Component.literal("§bWelcome to Abyssal Voyage! §7Chop the 3 oak trees, craft your vessel, and use the §fShipwright Wrench §7to build & sail."), false);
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

        // Dynamic pelagic encounter spawner around players venturing out into deep water
        if (now % 160L == 0L) {
            for (ServerPlayer player : level.players()) {
                if (player.isCreative() || player.isSpectator()) continue;
                double distFromIsland = Math.hypot(player.getX(), player.getZ());
                if (distFromIsland < 24.0) continue; // keep the tiny starter island calm

                AABB box = player.getBoundingBox().inflate(52.0, 28.0, 52.0);
                int existing = level.getEntitiesOfClass(GiantPiranhaEntity.class, box).size()
                        + level.getEntitiesOfClass(MegalodonEntity.class, box).size()
                        + level.getEntitiesOfClass(KrakenTentacleEntity.class, box).size()
                        + level.getEntitiesOfClass(AbyssalMantaEntity.class, box).size();
                if (existing >= 7) continue;

                double roll = level.random.nextDouble();
                double ang = level.random.nextDouble() * Math.PI * 2.0;
                double sx = player.getX() + Math.cos(ang) * (20.0 + level.random.nextDouble() * 18.0);
                double sz = player.getZ() + Math.sin(ang) * (20.0 + level.random.nextDouble() * 18.0);
                double sy = OceanWeatherEngine.SEA_LEVEL - 4.0;

                if (roll < 0.42) {
                    // Shark-sized piranha pack
                    int packSize = 1 + level.random.nextInt(2);
                    for (int i = 0; i < packSize; i++) {
                        GiantPiranhaEntity p = ModEntities.GIANT_PIRANHA.get().create(level);
                        if (p != null) {
                            p.moveTo(sx + i * 2.5, sy, sz, level.random.nextFloat() * 360f, 0);
                            level.addFreshEntity(p);
                        }
                    }
                } else if (roll < 0.68) {
                    MegalodonEntity m = ModEntities.MEGALODON.get().create(level);
                    if (m != null) {
                        m.moveTo(sx, sy - 4.0, sz, level.random.nextFloat() * 360f, 0);
                        level.addFreshEntity(m);
                    }
                } else if (roll < 0.86) {
                    // Kraken sends up 2 sinuous tentacles to try to capsize you!
                    int count = 2;
                    for (int i = 0; i < count; i++) {
                        KrakenTentacleEntity k = ModEntities.KRAKEN_TENTACLE.get().create(level);
                        if (k != null) {
                            double ka = ang + i * Math.PI;
                            k.moveTo(player.getX() + Math.cos(ka) * 8.5, OceanWeatherEngine.SEA_LEVEL - 2.5,
                                    player.getZ() + Math.sin(ka) * 8.5, level.random.nextFloat() * 360f, 0);
                            level.addFreshEntity(k);
                        }
                    }
                } else {
                    AbyssalMantaEntity manta = ModEntities.ABYSSAL_MANTA.get().create(level);
                    if (manta != null) {
                        manta.moveTo(sx, sy - 3.0, sz, level.random.nextFloat() * 360f, 0);
                        level.addFreshEntity(manta);
                    }
                }
            }
        }
    }
}
