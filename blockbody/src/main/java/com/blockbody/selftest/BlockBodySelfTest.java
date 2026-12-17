package com.blockbody.selftest;

import com.blockbody.BlockBodyMod;
import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import com.blockbody.eval.BlockEvaluationSummary;
import com.blockbody.eval.BlockEvaluator;
import com.blockbody.eval.BlockProfile;
import com.blockbody.eval.BlockTrait;
import com.blockbody.menu.ModMenus;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityEvent;
import org.slf4j.Logger;

public final class BlockBodySelfTest {
    private static final Logger LOG = BlockBodyMod.LOGGER;

    private BlockBodySelfTest() {}

    public static void run(MinecraftServer server) {
        try {
            testMenusAndRegistries();
            testAllBlockEvaluations();
            testBodyStateRoundtripAndHearts();
            testInventorySlotsAndDimensions(server);
            LOG.info("SELFTEST OK: all BlockBody menus, block evaluations, heart scaling, NBT roundtrip, inventory slots, and rolling head dimensions passed");
        } catch (Throwable t) {
            LOG.error("SELFTEST FAIL: {}", t.getMessage(), t);
        } finally {
            server.halt(false);
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void testMenusAndRegistries() {
        check(ModMenus.BODY_BUILDER.isPresent(), "BODY_BUILDER menu missing");
        LOG.info("SELFTEST REGISTRIES ok");
    }

    private static void testAllBlockEvaluations() {
        Block[] blocks = {
                Blocks.DIRT, Blocks.OAK_LOG, Blocks.STONE, Blocks.IRON_BLOCK,
                Blocks.DIAMOND_BLOCK, Blocks.OBSIDIAN, Blocks.MAGMA_BLOCK,
                Blocks.SLIME_BLOCK, Blocks.HONEY_BLOCK, Blocks.TNT, Blocks.SPONGE,
                Blocks.CACTUS, Blocks.GLASS, Blocks.BEACON, Blocks.NETHERITE_BLOCK,
                Blocks.SOUL_SAND, Blocks.ICE, Blocks.REDSTONE_BLOCK, Blocks.SCAFFOLDING
        };
        for (Block b : blocks) {
            BlockProfile p = BlockEvaluator.evaluate(b);
            check(p.heartCoreHalfHearts() >= 4, "Heart bonus too low for " + b);
        }
        check(BlockEvaluator.evaluate(Blocks.MAGMA_BLOCK).hasTrait(BlockTrait.FIRE_IMMUNITY), "Magma must grant FIRE_IMMUNITY");
        check(BlockEvaluator.evaluate(Blocks.SLIME_BLOCK).hasTrait(BlockTrait.BOUNCE_SLIME), "Slime must grant BOUNCE_SLIME");
        check(BlockEvaluator.evaluate(Blocks.TNT).hasTrait(BlockTrait.EXPLOSIVE_CORE), "TNT must grant EXPLOSIVE_CORE");
        check(BlockEvaluator.evaluate(Blocks.GLASS).hasTrait(BlockTrait.STEALTH_GLASS), "Glass must grant STEALTH_GLASS");
        check(BlockEvaluator.evaluate(Blocks.ICE).hasTrait(BlockTrait.FREEZE_ON_HIT), "Ice must grant FREEZE_ON_HIT");
        check(BlockEvaluator.evaluate(Blocks.DIAMOND_BLOCK).miningHarvestTier() >= 3, "Diamond arm must harvest tier 3+");
        LOG.info("SELFTEST BLOCK EVALUATOR ok");
    }

    private static void testBodyStateRoundtripAndHearts() {
        BodyState state = new BodyState();
        check(state.isJustRollingHead(), "Empty BodyState must be rolling head");
        BlockEvaluationSummary empty = BlockEvaluator.summarize(state);
        check(empty.maxHealth() == 4.0, "Rolling head must have 4.0 HP (2 hearts)");

        state.setStack(BodySlot.MAIN_ARM, new ItemStack(Items.DIRT, 64));
        state.setStack(BodySlot.TORSO, new ItemStack(Items.DIRT, 12));
        state.setStack(BodySlot.OFF_ARM, new ItemStack(Items.DIRT, 1));
        state.setStack(BodySlot.LEFT_LEG, new ItemStack(Items.DIRT, 1));
        state.setStack(BodySlot.RIGHT_LEG, new ItemStack(Items.DIRT, 1));
        check(!state.isJustRollingHead(), "Full dirt body is not rolling head");
        check(state.getStack(BodySlot.MAIN_ARM).getCount() == 1, "Body slot must clamp stack count to 1");

        state.setStack(BodySlot.HEART, new ItemStack(Items.DIAMOND_BLOCK, 1));
        BlockEvaluationSummary summary = BlockEvaluator.summarize(state);
        check(summary.maxHealth() >= 34.0, "Diamond Heart Core must greatly increase max hearts, got " + summary.maxHealth());

        CompoundTag saved = state.save();
        BodyState restored = new BodyState();
        restored.load(saved);
        check(state.equalsState(restored), "NBT roundtrip mismatch");
        LOG.info("SELFTEST BODY STATE & HEARTS ok");
    }

    private static void testInventorySlotsAndDimensions(MinecraftServer server) {
        var fp = FakePlayerFactory.getMinecraft(server.overworld());
        Inventory inv = fp.getInventory();
        InventoryMenu menu = new InventoryMenu(inv, true, fp);
        check(menu.slots.size() == 52, "Expected 52 slots in InventoryMenu (46 vanilla + 6 body), got " + menu.slots.size());
        check(menu.slots.get(45).x == 154 && menu.slots.get(45).y == 62, "Offhand slot must be moved to (154, 62)");
        check(menu.slots.get(46).mayPlace(new ItemStack(Items.OAK_LOG)), "Body slot must accept BlockItem");
        check(!menu.slots.get(46).mayPlace(new ItemStack(Items.STICK)), "Body slot must reject non-block item");

        // Rolling head dimensions via EntityEvent.Size
        EntityDimensions base = EntityDimensions.scalable(0.6f, 1.8f);
        EntityEvent.Size sizeEvt = new EntityEvent.Size(fp, Pose.STANDING, base, 1.62f);
        MinecraftForge.EVENT_BUS.post(sizeEvt);
        check(sizeEvt.getNewSize().height < 0.7f, "Rolling head height must be < 0.7, got " + sizeEvt.getNewSize().height);
        check(sizeEvt.getNewEyeHeight() < 0.5f, "Rolling head eye height must be < 0.5");
        LOG.info("SELFTEST INVENTORY & DIMENSIONS ok");
    }
}
