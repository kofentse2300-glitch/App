package com.grandlinefruits.server;

import com.grandlinefruits.ability.ComboDefinition;
import com.grandlinefruits.ability.DevilFruitAbility;
import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.capability.DevilFruitData;
import com.grandlinefruits.registry.ModEntities;
import com.grandlinefruits.registry.ModItems;
import com.grandlinefruits.world.TerrainDestruction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SelfTestRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger("grandlinefruits-selftest");

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("grandlinefruits.selftest")) return;

        MinecraftServer server = event.getServer();
        try {
            LOGGER.info("SELFTEST START: Grand Line: Devil Fruits (Forge 1.20.1)");
            if (ModItems.GUM_GUM_FRUIT.get() == null || ModItems.STRAW_HAT.get() == null) {
                throw new IllegalStateException("ModItems not registered!");
            }
            if (ModEntities.RUBBER_ATTACK.get() == null) {
                throw new IllegalStateException("ModEntities.RUBBER_ATTACK not registered!");
            }

            // Verify all abilities and combos
            for (DevilFruitAbility ability : DevilFruitAbility.all().values()) {
                if (ability.getCooldownMs() < 200 || ability.getCooldownMs() > 800) {
                    throw new IllegalStateException("Invalid cooldown for " + ability.getId());
                }
            }
            if (ComboDefinition.all().size() != 24 || ComboDefinition.COMBO_COOLDOWN_MS != 300L) {
                throw new IllegalStateException("Combo definitions mismatch");
            }

            // Verify capability NBT round-trip
            DevilFruitData d = new DevilFruitData();
            d.setHasGumGumFruit(true);
            d.setCurrentForm(GearForm.GEAR_5);
            DevilFruitData d2 = new DevilFruitData();
            d2.loadNbt(d.saveNbt());
            if (!d2.hasGumGumFruit() || d2.getCurrentForm() != GearForm.GEAR_5) {
                throw new IllegalStateException("NBT persistence failed!");
            }

            // Verify terrain cratering on live Forge 1.20.1 Overworld (stone broken, bedrock spared)
            ServerLevel level = server.overworld();
            BlockPos testPos = new BlockPos(0, 80, 0);
            for (int x = -3; x <= 3; x++) {
                for (int y = -2; y <= 2; y++) {
                    for (int z = -3; z <= 3; z++) {
                        level.setBlock(testPos.offset(x, y, z), Blocks.STONE.defaultBlockState(), 3);
                    }
                }
            }
            level.setBlock(testPos.below(1), Blocks.BEDROCK.defaultBlockState(), 3);
            int broken = TerrainDestruction.carveOrganicCrater(level, Vec3.atCenterOf(testPos), 3.2f, true);
            if (broken <= 0 || !level.getBlockState(testPos.below(1)).is(Blocks.BEDROCK)) {
                throw new IllegalStateException("Terrain crater check failed: broken=" + broken);
            }

            LOGGER.info("SELFTEST TERRAIN ok: broke {} stone blocks, bedrock spared", broken);
            LOGGER.info("SELFTEST OK: 6 forms, {} abilities, 24 combos passed on live Forge 1.20.1 server!",
                    DevilFruitAbility.all().size());
        } finally {
            server.halt(false);
        }
    }
}
