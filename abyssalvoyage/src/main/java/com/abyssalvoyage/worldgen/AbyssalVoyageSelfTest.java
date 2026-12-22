package com.abyssalvoyage.worldgen;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.core.FishingMinigameLogic;
import com.abyssalvoyage.core.IslandGeneratorMath;
import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.entity.GiantPiranhaEntity;
import com.abyssalvoyage.entity.KrakenEntity;
import com.abyssalvoyage.ship.ShipBuilder;
import com.abyssalvoyage.entity.MegalodonEntity;
import com.abyssalvoyage.item.ShipItem;
import com.abyssalvoyage.registry.ModEffects;
import com.abyssalvoyage.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AbyssalVoyageSelfTest {
    private AbyssalVoyageSelfTest() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("abyssalvoyage.selftest")) return;
        MinecraftServer server = event.getServer();
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        if (level == null) {
            AbyssalVoyageMod.LOGGER.error("SELFTEST FAIL: Overworld missing");
            server.halt(false);
            return;
        }
        try {
            // 1. Verify OceanWorldChunkGenerator is active on default minecraft:normal world!
            boolean isOceanGen = level.getChunkSource().getGenerator() instanceof OceanWorldChunkGenerator;
            AbyssalVoyageMod.LOGGER.info("SELFTEST GEN: {}", level.getChunkSource().getGenerator().getClass().getSimpleName());
            if (!isOceanGen) {
                throw new IllegalStateException("Overworld is NOT OceanWorldChunkGenerator! Got: " + level.getChunkSource().getGenerator().getClass().getName());
            }

            // 1b. The LevelStem mixin must convert ANY overworld generator into the ocean generator
            {
                var access = level.registryAccess();
                var flat = new net.minecraft.world.level.levelgen.FlatLevelSource(
                        net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings.getDefault(
                                access.lookupOrThrow(net.minecraft.core.registries.Registries.BIOME),
                                access.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET),
                                access.lookupOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE)));
                var overworldType = access.registryOrThrow(net.minecraft.core.registries.Registries.DIMENSION_TYPE)
                        .getHolderOrThrow(net.minecraft.world.level.dimension.BuiltinDimensionTypes.OVERWORLD);
                var stem = new net.minecraft.world.level.dimension.LevelStem(overworldType, flat);
                boolean forced = stem.generator() instanceof OceanWorldChunkGenerator;
                AbyssalVoyageMod.LOGGER.info("SELFTEST STEM-MIXIN: flat overworld stem became {}", stem.generator().getClass().getSimpleName());
                if (!forced) throw new IllegalStateException("LevelStem mixin did not force the ocean generator");
            }

            // 2. Verify tiny dry island at (0,0) with 3 oak trees!
            int groundY = IslandGeneratorMath.surfaceHeightAt(0, 0);
            var centerBlock = level.getBlockState(new BlockPos(0, groundY, 0));
            if (centerBlock.isAir() || centerBlock.is(Blocks.WATER)) {
                throw new IllegalStateException("Spawn center is NOT dry land! Block=" + centerBlock);
            }
            int treesFound = 0;
            for (int[] anchor : IslandGeneratorMath.OAK_TREE_ANCHORS) {
                int ty = IslandGeneratorMath.surfaceHeightAt(anchor[0], anchor[1]);
                if (level.getBlockState(new BlockPos(anchor[0], ty + 1, anchor[1])).is(Blocks.OAK_LOG)) {
                    treesFound++;
                }
            }
            AbyssalVoyageMod.LOGGER.info("SELFTEST ISLAND: centerY={} block={} trees={}", groundY, centerBlock.getBlock(), treesFound);
            if (treesFound != 3) {
                throw new IllegalStateException("Expected 3 oak trees on starter island, found " + treesFound);
            }

            // 3. Verify vast DEEP ocean surrounding island
            boolean surfaceWater = level.getBlockState(new BlockPos(64, 62, 0)).is(Blocks.WATER);
            boolean deepWater = level.getBlockState(new BlockPos(64, 0, 0)).is(Blocks.WATER);
            boolean seabedDeep = level.getBlockState(new BlockPos(64, -40, 0)).is(Blocks.WATER);
            AbyssalVoyageMod.LOGGER.info("SELFTEST OCEAN: surface={} mid={} deep={}", surfaceWater, deepWater, seabedDeep);
            if (!surfaceWater || !deepWater || !seabedDeep) {
                throw new IllegalStateException("Ocean is not deep water at (64,0)!");
            }

            // 4. Ship pipeline: item NBT roundtrip -> launch on the water -> real physics -> deck collision -> damage
            ShipBlueprint bp = ShipBlueprint.createStarterRaft();
            ItemStack packed = ShipItem.createFromBlueprint(bp);
            ShipBlueprint loaded = ShipBlueprint.load(packed.getTag().getCompound("Blueprint"));
            if (loaded.count() != bp.count() || loaded.helmIndex() < 0) {
                throw new IllegalStateException("Ship NBT roundtrip lost blocks or the steering wheel");
            }
            CustomShipEntity ship = ShipBuilder.launch(level, loaded, 70.5, 0.5, 0f);
            if (ship == null) throw new IllegalStateException("Ship failed to launch");
            double maxTilt = 0;
            for (int i = 0; i < 400; i++) {
                ship.tick();
                maxTilt = Math.max(maxTilt, ship.getBody().tiltDeg());
            }
            double surf = com.abyssalvoyage.core.OceanWeatherEngine.sampleWaveHeight(ship.getX(), ship.getZ(), level.getGameTime(), OceanWorldEvents.getCurrentWeather());
            AbyssalVoyageMod.LOGGER.info("SELFTEST SHIP: blocks={} y={} surface={} maxTilt={} flooded={} wet={}",
                    loaded.count(), ship.getY(), surf, maxTilt, ship.getBody().floodedRatio, ship.getBody().wetFraction);
            if (Math.abs(ship.getY() - surf) > 3.0 || maxTilt > 30.0) {
                throw new IllegalStateException("Ship does not float stably (y=" + ship.getY() + " surface=" + surf + " tilt=" + maxTilt + ")");
            }
            java.util.List<net.minecraft.world.phys.shapes.VoxelShape> shapes = new java.util.ArrayList<>();
            ship.collectShapes(ship.getBoundingBox(), shapes);
            if (shapes.size() < 10) throw new IllegalStateException("Ship deck has no collision shapes");
            AbyssalVoyageMod.LOGGER.info("SELFTEST SHIP COLLISION: {} shapes", shapes.size());

            // piranhas must chew the hull
            int before = ship.getBlueprint().count();
            GiantPiranhaEntity pir = ModEntities.GIANT_PIRANHA.get().create(level);
            if (pir == null) throw new IllegalStateException("Piranha failed to instantiate");
            pir.moveTo(ship.getX() + 6, 58, ship.getZ(), 0, 0);
            level.addFreshEntity(pir);
            for (int i = 0; i < 400; i++) { pir.tick(); ship.tick(); }
            int after = ship.getBlueprint().count();
            AbyssalVoyageMod.LOGGER.info("SELFTEST PIRANHA: hull blocks {} -> {}", before, after);
            if (after >= before) throw new IllegalStateException("Piranha did not damage the ship");
            pir.discard();

            // pack-back path
            int cell = ship.getBlueprint().helmIndex();
            if (cell < 0) throw new IllegalStateException("Steering wheel lost");
            ship.discard();

            // 5. Creatures persist and stay deep; tranquilizer immobilizes
            MegalodonEntity meg = ModEntities.MEGALODON.get().create(level);
            if (meg == null) throw new IllegalStateException("MegalodonEntity failed to instantiate");
            meg.moveTo(90, 40, 0, 0, 0);
            level.addFreshEntity(meg);
            if (!meg.isPersistenceRequired()) throw new IllegalStateException("Megalodon is not persistent (would despawn)");
            double highest = -999;
            for (int i = 0; i < 300; i++) { meg.tick(); highest = Math.max(highest, meg.getY()); }
            double msurf = com.abyssalvoyage.core.OceanWeatherEngine.SEA_LEVEL;
            AbyssalVoyageMod.LOGGER.info("SELFTEST MEGALODON: alive={} highestY={} surface={}", meg.isAlive(), highest, msurf);
            if (!meg.isAlive() || highest > msurf - 3.0) throw new IllegalStateException("Megalodon surfaced or died while idle");
            meg.addSedation(140.0f);
            if (!meg.isFullySedated() || !meg.canCaptureWithHarpoon()) {
                throw new IllegalStateException("Megalodon did NOT become immobilized/capturable after tranq dose!");
            }
            AbyssalVoyageMod.LOGGER.info("SELFTEST TRANQ: meg sedation={}/{} capturable={}", meg.getSedation(), meg.getMaxSedation(), meg.canCaptureWithHarpoon());
            meg.discard();
            KrakenEntity kr = ModEntities.KRAKEN.get().create(level);
            if (kr == null) throw new IllegalStateException("KrakenEntity failed to instantiate");
            kr.moveTo(100, 30, 20, 0, 0);
            level.addFreshEntity(kr);
            for (int i = 0; i < 100; i++) kr.tick();
            if (!kr.isAlive()) throw new IllegalStateException("Kraken died while idle");
            kr.discard();

            // 6. Verify Fishing minigame R-spam resolves cleanly
            var reel = new FishingMinigameLogic.ReelState(FishingMinigameLogic.CatchRarity.MYTHIC, "Crown of the Kraken");
            var res = FishingMinigameLogic.Result.IN_PROGRESS;
            for (int i = 0; i < 60 && res == FishingMinigameLogic.Result.IN_PROGRESS; i++) {
                res = reel.applyReelPress();
                for (int t = 0; t < 4 && res == FishingMinigameLogic.Result.IN_PROGRESS; t++) {
                    res = reel.tick();
                }
            }
            if (res != FishingMinigameLogic.Result.CAUGHT) {
                throw new IllegalStateException("Fishing R-spam failed to catch mythic fish: " + res);
            }
            AbyssalVoyageMod.LOGGER.info("SELFTEST OK: All Abyssal Voyage ocean, 3-tree island, ship, tranq & fishing checks passed!");
        } catch (Throwable t) {
            AbyssalVoyageMod.LOGGER.error("SELFTEST FAILED:", t);
        } finally {
            server.halt(false);
        }
    }
}
