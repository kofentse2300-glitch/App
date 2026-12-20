package com.abyssalvoyage.worldgen;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.core.FishingMinigameLogic;
import com.abyssalvoyage.core.IslandGeneratorMath;
import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.entity.CustomShipEntity;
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

            // 4. Verify ShipBlueprint NBT roundtrip + CustomShipEntity spawn
            ShipBlueprint bp = ShipBlueprint.createStarterRaft();
            ItemStack packed = ShipItem.createFromBlueprint(bp);
            ShipBlueprint loaded = ShipBlueprint.loadFromTag(packed.getTag().getCompound("Blueprint"));
            CustomShipEntity ship = ModEntities.CUSTOM_SHIP.get().create(level);
            if (ship == null) throw new IllegalStateException("CustomShipEntity failed to instantiate");
            ship.applyBlueprint(loaded);
            ship.moveTo(28, 63, 0, 0, 0);
            level.addFreshEntity(ship);
            if (ship.getBlueprint().getVoxels().size() < 10) {
                throw new IllegalStateException("Ship blueprint missing blocks!");
            }
            AbyssalVoyageMod.LOGGER.info("SELFTEST SHIP: name={} blocks={} helm={}", ship.getShipName(), ship.getBlueprint().getVoxels().size(), ship.getBlueprint().getHelmOffset());
            ship.discard();

            // 5. Verify Megalodon tranquilizer immobilization
            MegalodonEntity meg = ModEntities.MEGALODON.get().create(level);
            if (meg == null) throw new IllegalStateException("MegalodonEntity failed to instantiate");
            meg.moveTo(40, 60, 0, 0, 0);
            level.addFreshEntity(meg);
            meg.addSedation(140.0f);
            meg.addEffect(new MobEffectInstance(ModEffects.SEDATED.get(), 200, 2));
            if (!meg.isFullySedated() || !meg.canCaptureWithHarpoon()) {
                throw new IllegalStateException("Megalodon did NOT become immobilized/capturable after tranq dose!");
            }
            AbyssalVoyageMod.LOGGER.info("SELFTEST TRANQ: meg sedation={}/{} capturable={}", meg.getSedation(), meg.getMaxSedation(), meg.canCaptureWithHarpoon());
            meg.discard();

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
