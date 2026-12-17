package com.blockbody;

import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import com.blockbody.eval.BlockEvaluationSummary;
import com.blockbody.eval.BlockEvaluator;
import com.blockbody.eval.BlockInputs;
import com.blockbody.eval.BlockProfile;
import com.blockbody.eval.BlockTrait;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BlockEvaluatorTest {

    @Test
    void rollingHeadStartsAtTwoHearts() {
        String[] emptyIds = {"", "", "", "", "", ""};
        BlockEvaluationSummary s = BlockEvaluator.summarizeProfiles(
                BlockEvaluator.EMPTY_PROFILE, BlockEvaluator.EMPTY_PROFILE, BlockEvaluator.EMPTY_PROFILE,
                BlockEvaluator.EMPTY_PROFILE, BlockEvaluator.EMPTY_PROFILE, BlockEvaluator.EMPTY_PROFILE,
                emptyIds
        );
        assertEquals(4.0, s.maxHealth(), 0.001);
        assertEquals(2.0, s.maxHearts(), 0.001);
        assertEquals("Rolling Head", s.synergyName());
    }

    @Test
    void fullDirtBodyReachesFivePlusSynergyHearts() {
        BlockProfile dirt = BlockEvaluator.evaluatePure(BlockInputs.simple("dirt", 0.5f, 0.5f, 0));
        String[] dirtBody = {"minecraft:dirt", "minecraft:dirt", "minecraft:dirt", "", "minecraft:dirt", "minecraft:dirt"};
        BlockEvaluationSummary s = BlockEvaluator.summarizeProfiles(
                dirt, dirt, dirt, BlockEvaluator.EMPTY_PROFILE, dirt, dirt, dirtBody
        );
        // 4 base + 2 torso + 4 limbs = 10 half-hearts (5 hearts) + 2 half-hearts pure set bonus = 12 half-hearts (6 hearts)
        assertEquals(12.0, s.maxHealth(), 0.001);
        assertTrue(s.synergyName().contains("Pure"));
    }

    @Test
    void heartSlotMassivelyIncreasesHeartsAndAddsTraits() {
        BlockProfile dirt = BlockEvaluator.evaluatePure(BlockInputs.simple("dirt", 0.5f, 0.5f, 0));
        BlockProfile diamond = BlockEvaluator.evaluatePure(BlockInputs.simple("diamond_block", 5.0f, 6.0f, 0));
        BlockProfile beacon = BlockEvaluator.evaluatePure(BlockInputs.simple("beacon", 3.0f, 3.0f, 15));

        String[] withDiamondHeart = {"minecraft:dirt", "minecraft:dirt", "minecraft:dirt", "minecraft:diamond_block", "minecraft:dirt", "minecraft:dirt"};
        BlockEvaluationSummary sDiamond = BlockEvaluator.summarizeProfiles(
                dirt, dirt, dirt, diamond, dirt, dirt, withDiamondHeart
        );
        // 12 + 24 (diamond heart core) = 36 half-hearts = 18 hearts
        assertEquals(36.0, sDiamond.maxHealth(), 0.001);
        assertTrue(sDiamond.hasTrait(BlockTrait.LOOT_FORTUNE));
        assertTrue(sDiamond.hasTrait(BlockTrait.SHIELD_WARD));

        assertTrue(beacon.heartCoreHalfHearts() > diamond.heartCoreHalfHearts());
        assertTrue(beacon.hasTrait(BlockTrait.REGEN_NATURE));
        assertTrue(beacon.hasTrait(BlockTrait.HASTE_ENERGY));
    }

    @Test
    void dynamicEvaluatorHandlesArbitraryModdedBlocks() {
        BlockInputs moddedCrystal = new BlockInputs(
                "mythril_glow_block", 12.0f, 40.0f, 14,
                0.6f, 1.0f, 1.0f,
                false, false, false, false, false, false, false, false,
                true, false, false, false, true, false, false, false
        );
        BlockProfile p = BlockEvaluator.evaluatePure(moddedCrystal);
        assertTrue(p.heartCoreHalfHearts() >= 16);
        assertTrue(p.miningHarvestTier() >= 3);
        assertTrue(p.hasTrait(BlockTrait.LUMINOUS));
        assertTrue(p.hasTrait(BlockTrait.LOOT_FORTUNE));
        assertTrue(p.hasTrait(BlockTrait.SHIELD_WARD));
    }

    @Test
    void bodySlotIndexIntegrity() {
        assertEquals(6, BodyState.SLOT_COUNT);
        for (BodySlot slot : BodySlot.values()) {
            assertEquals(slot, BodySlot.byIndex(slot.index()));
        }
    }
}
