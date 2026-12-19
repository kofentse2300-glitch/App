package com.yonkofruits.server;

import com.yonkofruits.YonkoFruitsMod;
import com.yonkofruits.core.FruitCatalog;
import com.yonkofruits.core.FruitType;
import com.yonkofruits.core.YonkoState;
import com.yonkofruits.registry.ModEntities;
import com.yonkofruits.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod.EventBusSubscriber(modid = YonkoFruitsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class YonkoSelfTest {
    private static final Logger LOGGER = LogManager.getLogger("yonkofruits-selftest");

    private YonkoSelfTest() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!"true".equalsIgnoreCase(System.getProperty("yonkofruits.selftest"))) return;

        LOGGER.info("SELFTEST START: Yonko Devil Fruits (Forge 1.20.1)");
        try {
            int totalForms = 0;
            int totalAbilities = 0;
            for (FruitType fruit : FruitCatalog.playableFruits()) {
                totalForms += FruitCatalog.getForms(fruit).size();
                totalAbilities += FruitCatalog.getAbilities(fruit).size();
                YonkoState state = new YonkoState();
                state.setFruit(fruit);
                if (!state.tryConsume(FruitCatalog.getAbility(fruit, 0))) {
                    throw new IllegalStateException("Ability 0 failed to trigger for " + fruit);
                }
            }

            if (ModItems.GUM_NIKA_FRUIT.get() == null || ModItems.DRAGON_FRUIT.get() == null
                    || ModItems.MAGNET_FRUIT.get() == null || ModItems.PHOENIX_FRUIT.get() == null) {
                throw new IllegalStateException("One or more fruit items missing!");
            }
            if (ModEntities.ABILITY_VFX.get() == null || ModEntities.TRANSFORMATION_AVATAR.get() == null) {
                throw new IllegalStateException("One or more VFX entities missing!");
            }

            ServerLevel overworld = event.getServer().overworld();
            BlockPos testPos = new BlockPos(10, 90, 10);
            overworld.setBlockAndUpdate(testPos, Blocks.STONE.defaultBlockState());
            AbilityExecutor.carveCrater(overworld, testPos, 1);
            if (!overworld.getBlockState(testPos).isAir()) {
                throw new IllegalStateException("Crater carve failed!");
            }
            overworld.setBlockAndUpdate(testPos, Blocks.BEDROCK.defaultBlockState());
            AbilityExecutor.carveCrater(overworld, testPos, 1);
            if (!overworld.getBlockState(testPos).is(Blocks.BEDROCK)) {
                throw new IllegalStateException("Bedrock was destroyed!");
            }

            LOGGER.info("SELFTEST OK: 4 fruits, {} forms, {} abilities, entities & terrain passed on Forge 1.20.1!", totalForms, totalAbilities);
            event.getServer().halt(false);
        } catch (Throwable t) {
            LOGGER.error("SELFTEST FAILED", t);
            event.getServer().halt(false);
            throw new RuntimeException(t);
        }
    }
}
