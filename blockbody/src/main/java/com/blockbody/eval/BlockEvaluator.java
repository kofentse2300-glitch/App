package com.blockbody.eval;

import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BlockEvaluator {
    private static final Map<ResourceLocation, BlockProfile> CACHE = new ConcurrentHashMap<>();

    public static final BlockProfile EMPTY_PROFILE = new BlockProfile(
            "None", 0, 0, 0, 0.0, 0.0, 0.0,
            0.0, 0.0, 1.0f, 0, 0.0, 0.0f, 0.0f, 0.0,
            EnumSet.noneOf(BlockTrait.class)
    );

    private BlockEvaluator() {}

    public static void clearCache() {
        CACHE.clear();
    }

    public static BlockProfile evaluate(Block block) {
        if (block == null || block == Blocks.AIR) {
            return EMPTY_PROFILE;
        }
        return evaluate(block.defaultBlockState(), null);
    }

    public static BlockProfile evaluate(BlockState state, @Nullable Level level) {
        if (state == null || state.isAir()) {
            return EMPTY_PROFILE;
        }
        Block block = state.getBlock();
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
        if (key != null) {
            BlockProfile cached = CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }
        BlockInputs inputs = extractInputs(state, key, level);
        BlockProfile profile = evaluatePure(inputs);
        if (key != null) {
            CACHE.put(key, profile);
        }
        return profile;
    }

    private static BlockInputs extractInputs(BlockState state, @Nullable ResourceLocation key, @Nullable Level level) {
        Block block = state.getBlock();
        String path = key != null ? key.getPath() : "unknown";
        float hardness = 1.0f;
        try {
            hardness = state.getDestroySpeed(level != null ? level : EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        } catch (Throwable ignored) {
            hardness = 1.0f;
        }
        float resistance = block.getExplosionResistance();
        int light = 0;
        try {
            light = state.getLightEmission();
        } catch (Throwable ignored) {
            light = 0;
        }
        boolean flammable = false;
        try {
            flammable = state.ignitedByLava();
        } catch (Throwable ignored) {
            flammable = false;
        }
        boolean transparentGlass = !state.canOcclude() && (path.contains("glass") || state.is(BlockTags.IMPERMEABLE));

        return new BlockInputs(
                path,
                hardness,
                resistance,
                light,
                block.getFriction(),
                block.getSpeedFactor(),
                block.getJumpFactor(),
                flammable,
                state.is(BlockTags.CLIMBABLE),
                state.is(BlockTags.SOUL_SPEED_BLOCKS),
                state.is(BlockTags.LOGS),
                state.is(BlockTags.PLANKS),
                state.is(BlockTags.LEAVES),
                state.is(BlockTags.WOOL),
                state.is(BlockTags.ICE),
                state.is(BlockTags.BEACON_BASE_BLOCKS),
                state.is(BlockTags.ANVIL),
                state.is(BlockTags.NEEDS_STONE_TOOL),
                state.is(BlockTags.NEEDS_IRON_TOOL),
                state.is(BlockTags.NEEDS_DIAMOND_TOOL),
                state.is(BlockTags.WITHER_IMMUNE),
                state.is(BlockTags.DRAGON_IMMUNE),
                transparentGlass
        );
    }

    public static BlockProfile evaluatePure(BlockInputs in) {
        String id = in.idPath().toLowerCase();
        EnumSet<BlockTrait> traits = EnumSet.noneOf(BlockTrait.class);

        // 1. Signature iconic block overrides for deeply distinctive gameplay
        if (id.equals("bedrock")) {
            traits.add(BlockTrait.FIRE_IMMUNITY);
            traits.add(BlockTrait.HEAVY_SLAM);
            traits.add(BlockTrait.SHIELD_WARD);
            return new BlockProfile("Unbreakable", 40, 8, 3, 12.0, 3.5, 4.0, 7.0, -0.15, 3.5f, 4, -0.005, 0.0f, 0.25f, 0.25, traits);
        }
        if (id.equals("dragon_egg")) {
            traits.add(BlockTrait.LEVITATION_FEATHER);
            traits.add(BlockTrait.SHIELD_WARD);
            traits.add(BlockTrait.LUMINOUS);
            traits.add(BlockTrait.LOOT_FORTUNE);
            return new BlockProfile("Mythic", 40, 8, 3, 9.0, 2.5, 3.0, 8.0, 0.6, 3.6f, 4, 0.04, 0.22f, 0.50f, 0.20, traits);
        }
        if (id.equals("beacon")) {
            traits.add(BlockTrait.LUMINOUS);
            traits.add(BlockTrait.SHIELD_WARD);
            traits.add(BlockTrait.REGEN_NATURE);
            traits.add(BlockTrait.HASTE_ENERGY);
            return new BlockProfile("Beacon", 32, 7, 2, 8.0, 2.5, 2.5, 6.5, 0.6, 3.2f, 3, 0.035, 0.14f, 0.20f, 0.15, traits);
        }
        if (id.contains("netherite")) {
            traits.add(BlockTrait.FIRE_IMMUNITY);
            traits.add(BlockTrait.HEAVY_SLAM);
            traits.add(BlockTrait.WITHER_TOUCH);
            return new BlockProfile("Netherite", 32, 8, 3, 11.0, 3.2, 4.0, 8.5, 0.15, 3.8f, 4, 0.008, 0.0f, 0.15f, 0.25, traits);
        }
        if (id.contains("diamond_block") || id.equals("diamond_ore") || id.equals("deepslate_diamond_ore")) {
            traits.add(BlockTrait.LOOT_FORTUNE);
            traits.add(BlockTrait.SHIELD_WARD);
            return new BlockProfile("Diamond", 24, 6, 2, 9.5, 2.8, 3.0, 7.0, 0.35, 3.3f, 3, 0.015, 0.05f, 0.10f, 0.15, traits);
        }
        if (id.contains("emerald_block") || id.equals("emerald_ore") || id.equals("deepslate_emerald_ore")) {
            traits.add(BlockTrait.LOOT_FORTUNE);
            traits.add(BlockTrait.REGEN_NATURE);
            return new BlockProfile("Emerald", 24, 6, 2, 8.0, 2.4, 2.0, 6.0, 0.45, 3.0f, 3, 0.025, 0.08f, 0.10f, 0.10, traits);
        }
        if (id.contains("crying_obsidian")) {
            traits.add(BlockTrait.FIRE_IMMUNITY);
            traits.add(BlockTrait.WITHER_TOUCH);
            traits.add(BlockTrait.LUMINOUS);
            return new BlockProfile("Crying Obsidian", 20, 6, 2, 9.0, 2.6, 3.0, 6.5, -0.1, 2.5f, 3, 0.0, 0.0f, 0.10f, 0.22, traits);
        }
        if (id.contains("obsidian") || id.equals("reinforced_deepslate")) {
            traits.add(BlockTrait.FIRE_IMMUNITY);
            traits.add(BlockTrait.HEAVY_SLAM);
            traits.add(BlockTrait.SHIELD_WARD);
            return new BlockProfile("Obsidian", 20, 6, 2, 10.0, 3.0, 3.5, 6.5, -0.2, 2.4f, 3, -0.004, 0.0f, 0.10f, 0.25, traits);
        }
        if (id.contains("enchanting_table")) {
            traits.add(BlockTrait.SHIELD_WARD);
            traits.add(BlockTrait.LOOT_FORTUNE);
            traits.add(BlockTrait.LUMINOUS);
            return new BlockProfile("Arcane", 28, 6, 2, 7.0, 2.0, 2.0, 5.5, 0.4, 2.6f, 3, 0.02, 0.10f, 0.15f, 0.15, traits);
        }
        if (id.contains("iron_block") || id.contains("raw_iron_block")) {
            traits.add(BlockTrait.HEAVY_SLAM);
            return new BlockProfile("Ferrous", 12, 5, 2, 7.0, 2.2, 1.5, 5.0, 0.0, 2.2f, 2, 0.004, 0.0f, 0.05f, 0.15, traits);
        }
        if (id.contains("anvil")) {
            traits.add(BlockTrait.HEAVY_SLAM);
            return new BlockProfile("Anvil", 14, 5, 2, 8.0, 2.5, 2.0, 7.5, -0.35, 2.2f, 2, -0.008, 0.0f, 0.0f, 0.25, traits);
        }
        if (id.contains("gold_block") || id.contains("raw_gold_block")) {
            traits.add(BlockTrait.LOOT_FORTUNE);
            traits.add(BlockTrait.REGEN_NATURE);
            return new BlockProfile("Gilded", 14, 4, 2, 5.5, 1.8, 1.0, 4.5, 0.45, 2.8f, 2, 0.02, 0.05f, 0.05f, 0.10, traits);
        }
        if (id.contains("redstone_block")) {
            traits.add(BlockTrait.HASTE_ENERGY);
            traits.add(BlockTrait.LUMINOUS);
            return new BlockProfile("Redstone", 14, 4, 2, 5.0, 1.5, 0.5, 4.5, 0.85, 2.9f, 2, 0.035, 0.08f, 0.05f, 0.05, traits);
        }
        if (id.contains("lapis_block")) {
            traits.add(BlockTrait.LOOT_FORTUNE);
            traits.add(BlockTrait.SHIELD_WARD);
            return new BlockProfile("Lapis", 14, 4, 2, 5.0, 1.5, 1.0, 4.0, 0.3, 2.1f, 2, 0.015, 0.06f, 0.05f, 0.05, traits);
        }
        if (id.contains("copper_block") || id.contains("cut_copper") || id.contains("oxidized_copper")) {
            traits.add(BlockTrait.HASTE_ENERGY);
            return new BlockProfile("Copper", 10, 4, 1, 5.0, 1.6, 0.5, 4.0, 0.25, 2.0f, 2, 0.015, 0.04f, 0.05f, 0.08, traits);
        }
        if (id.contains("magma")) {
            traits.add(BlockTrait.FIRE_IMMUNITY);
            traits.add(BlockTrait.IGNITE_ON_HIT);
            return new BlockProfile("Volcanic", 14, 4, 2, 4.5, 1.5, 1.0, 5.5, 0.15, 1.9f, 1, 0.015, 0.04f, 0.0f, 0.08, traits);
        }
        if (id.equals("tnt")) {
            traits.add(BlockTrait.EXPLOSIVE_CORE);
            traits.add(BlockTrait.IGNITE_ON_HIT);
            return new BlockProfile("Volatile", 14, 3, 1, 3.0, 1.0, 0.0, 6.0, 0.25, 1.6f, 1, 0.025, 0.10f, 0.05f, 0.0, traits);
        }
        if (id.contains("slime")) {
            traits.add(BlockTrait.BOUNCE_SLIME);
            return new BlockProfile("Elastic", 10, 3, 1, 3.0, 1.0, 0.5, 3.5, 0.2, 1.4f, 0, 0.018, 0.36f, 0.55f, 0.05, traits);
        }
        if (id.contains("honey")) {
            traits.add(BlockTrait.STICKY_HONEY);
            traits.add(BlockTrait.REGEN_NATURE);
            return new BlockProfile("Viscous", 10, 3, 1, 3.5, 1.2, 0.5, 3.0, -0.1, 1.3f, 0, 0.0, 0.0f, 0.45f, 0.10, traits);
        }
        if (id.contains("cactus")) {
            traits.add(BlockTrait.THORNS);
            return new BlockProfile("Spined", 8, 3, 1, 3.0, 1.0, 0.0, 4.5, 0.15, 1.4f, 0, 0.008, 0.0f, 0.0f, 0.0, traits);
        }
        if (id.contains("sponge")) {
            traits.add(BlockTrait.AQUATIC);
            return new BlockProfile("Aquatic", 10, 3, 1, 3.0, 1.0, 0.0, 2.5, 0.1, 1.5f, 0, 0.012, 0.05f, 0.20f, 0.05, traits);
        }
        if (id.contains("prismarine") || id.equals("sea_lantern") || id.equals("conduit")) {
            traits.add(BlockTrait.AQUATIC);
            if (in.lightEmission() > 0 || id.equals("sea_lantern") || id.equals("conduit")) {
                traits.add(BlockTrait.LUMINOUS);
            }
            return new BlockProfile("Oceanic", 14, 4, 2, 5.5, 1.7, 1.0, 4.5, 0.25, 2.1f, 2, 0.022, 0.08f, 0.10f, 0.10, traits);
        }
        if (id.contains("glowstone") || id.contains("shroomlight") || id.contains("froglight") || id.contains("jack_o_lantern") || id.contains("redstone_lamp")) {
            traits.add(BlockTrait.LUMINOUS);
            return new BlockProfile("Luminous", 12, 3, 1, 3.5, 1.0, 0.5, 3.5, 0.3, 1.7f, 1, 0.02, 0.06f, 0.10f, 0.05, traits);
        }
        if (id.equals("soul_sand") || id.equals("soul_soil") || in.soulSpeed()) {
            traits.add(BlockTrait.SOUL_STRIDE);
            traits.add(BlockTrait.WITHER_TOUCH);
            return new BlockProfile("Soul", 10, 3, 1, 3.5, 1.2, 0.5, 4.0, 0.1, 1.5f, 0, 0.032, 0.04f, 0.15f, 0.08, traits);
        }
        if (in.isIce() || id.contains("ice")) {
            traits.add(BlockTrait.FREEZE_ON_HIT);
            traits.add(BlockTrait.ICE_SKATE);
            return new BlockProfile("Cryo", 10, 3, 1, 4.0, 1.2, 0.5, 4.0, 0.25, 1.7f, 1, 0.045, 0.04f, 0.0f, 0.0, traits);
        }
        if (in.transparentGlass() || id.contains("glass")) {
            traits.add(BlockTrait.STEALTH_GLASS);
            return new BlockProfile("Refractive", 8, 2, 1, 2.0, 0.8, 0.0, 3.0, 0.35, 1.5f, 0, 0.022, 0.05f, 0.0f, 0.0, traits);
        }
        if (id.equals("hay_block") || in.isWool() || id.contains("wool")) {
            traits.add(BlockTrait.LEVITATION_FEATHER);
            return new BlockProfile("Cushioned", 8, 3, 1, 2.5, 0.8, 0.0, 2.0, 0.15, 1.2f, 0, 0.015, 0.08f, 0.45f, 0.0, traits);
        }
        if (id.equals("scaffolding") || in.climbable()) {
            traits.add(BlockTrait.WALL_CLIMB);
            return new BlockProfile("Agile", 8, 2, 1, 2.0, 0.8, 0.0, 2.5, 0.3, 1.4f, 0, 0.025, 0.12f, 0.20f, 0.0, traits);
        }
        if (in.isLeaf() || id.contains("moss") || id.equals("grass_block") || id.equals("melon") || id.equals("pumpkin") || id.equals("cake")) {
            traits.add(BlockTrait.REGEN_NATURE);
            return new BlockProfile("Verdant", 6, 2, 1, 2.0, 0.6, 0.0, 2.0, 0.15, 1.25f, 0, 0.015, 0.06f, 0.20f, 0.0, traits);
        }
        if (id.equals("dirt") || id.equals("coarse_dirt") || id.equals("rooted_dirt") || id.equals("mud") || id.equals("sand") || id.equals("red_sand") || id.equals("gravel") || id.equals("clay")) {
            return new BlockProfile("Earthen", 4, 2, 1, 1.5, 0.5, 0.0, 2.0, 0.0, 1.15f, 0, 0.008, 0.0f, 0.10f, 0.02, traits);
        }
        if (in.isLog() || in.isPlank() || id.contains("_log") || id.contains("_wood") || id.contains("planks")) {
            return new BlockProfile("Timber", 6, 3, 1, 3.0, 1.0, 0.0, 3.0, 0.1, 1.45f, 0, 0.012, 0.04f, 0.10f, 0.04, traits);
        }
        if (id.equals("coal_block")) {
            traits.add(BlockTrait.IGNITE_ON_HIT);
            return new BlockProfile("Combustible", 8, 3, 1, 4.0, 1.4, 0.5, 4.0, 0.1, 1.7f, 1, 0.01, 0.0f, 0.05f, 0.08, traits);
        }
        if (id.contains("amethyst") || id.contains("quartz")) {
            traits.add(BlockTrait.LOOT_FORTUNE);
            if (id.contains("amethyst")) traits.add(BlockTrait.LUMINOUS);
            return new BlockProfile("Crystalline", 12, 4, 2, 5.0, 1.6, 1.0, 4.5, 0.35, 2.1f, 2, 0.02, 0.08f, 0.05f, 0.08, traits);
        }
        if (id.contains("end_stone") || id.contains("purpur") || id.contains("shulker")) {
            traits.add(BlockTrait.LEVITATION_FEATHER);
            return new BlockProfile("Ender", 12, 4, 2, 5.5, 1.7, 1.0, 4.5, 0.2, 2.1f, 2, 0.02, 0.16f, 0.35f, 0.10, traits);
        }
        if (id.contains("sculk")) {
            traits.add(BlockTrait.STEALTH_GLASS);
            traits.add(BlockTrait.WITHER_TOUCH);
            return new BlockProfile("Sculk", 12, 4, 2, 4.5, 1.5, 1.0, 5.0, 0.35, 2.0f, 2, 0.028, 0.08f, 0.15f, 0.08, traits);
        }
        if (id.contains("stone") || id.contains("deepslate") || id.contains("bricks") || id.contains("terracotta") || id.contains("concrete") || id.contains("netherrack") || id.contains("basalt") || id.contains("blackstone")) {
            if (id.contains("netherrack") || id.contains("basalt") || id.contains("blackstone")) {
                traits.add(BlockTrait.FIRE_IMMUNITY);
            }
            boolean deep = id.contains("deepslate") || id.contains("blackstone") || id.contains("basalt");
            return new BlockProfile(deep ? "Basaltic" : "Stone", deep ? 8 : 6, deep ? 4 : 3, 1, deep ? 5.0 : 4.0, deep ? 1.5 : 1.2, deep ? 1.0 : 0.5, deep ? 4.0 : 3.5, -0.05, deep ? 1.85f : 1.65f, 1, 0.0, 0.0f, 0.0f, deep ? 0.12 : 0.08, traits);
        }

        // 2. Universal fallback evaluator for ANY other vanilla or modded block!
        float h = in.hardness() < 0 ? 50.0f : Math.min(50.0f, Math.max(0.1f, in.hardness()));
        float r = Math.min(1200.0f, Math.max(0.0f, in.explosionResistance()));

        // Infer traits from physical properties & ID keywords
        if (in.lightEmission() >= 8 || id.contains("glow") || id.contains("lamp") || id.contains("lantern") || id.contains("torch")) {
            traits.add(BlockTrait.LUMINOUS);
        }
        if (id.contains("fire") || id.contains("flame") || id.contains("lava") || id.contains("blaze") || id.contains("ember") || id.contains("furnace")) {
            traits.add(BlockTrait.FIRE_IMMUNITY);
            traits.add(BlockTrait.IGNITE_ON_HIT);
        }
        if (id.contains("frost") || id.contains("snow") || id.contains("glacial")) {
            traits.add(BlockTrait.FREEZE_ON_HIT);
            if (in.friction() > 0.75f) traits.add(BlockTrait.ICE_SKATE);
        }
        if (id.contains("spike") || id.contains("thorn") || id.contains("dripstone") || id.contains("berry")) {
            traits.add(BlockTrait.THORNS);
        }
        if (in.jumpFactor() > 1.05f || id.contains("bounce") || id.contains("spring")) {
            traits.add(BlockTrait.BOUNCE_SLIME);
        }
        if (in.climbable() || id.contains("ladder") || id.contains("vine")) {
            traits.add(BlockTrait.WALL_CLIMB);
        }
        if (id.contains("kelp") || id.contains("coral") || id.contains("water") || id.contains("aqua")) {
            traits.add(BlockTrait.AQUATIC);
        }
        if (in.isBeaconBase() || id.contains("ruby") || id.contains("sapphire") || id.contains("mythril") || id.contains("cobalt")) {
            traits.add(BlockTrait.LOOT_FORTUNE);
            traits.add(BlockTrait.SHIELD_WARD);
        }
        if (in.witherImmune() || in.dragonImmune() || r >= 100.0f) {
            traits.add(BlockTrait.FIRE_IMMUNITY);
            traits.add(BlockTrait.HEAVY_SLAM);
        }

        int tier = 0;
        if (in.dragonImmune() || h >= 40.0f) tier = 4;
        else if (in.needsDiamond() || h >= 10.0f) tier = 3;
        else if (in.needsIron() || in.isBeaconBase() || h >= 3.0f) tier = 2;
        else if (in.needsStone() || h >= 1.2f) tier = 1;

        int heartCoreHalfHearts = Math.max(4, Math.min(36,
                4 + Math.round((float) Math.sqrt(h) * 3.0f + (float) Math.log1p(r) * 1.8f + (in.lightEmission() >= 10 ? 2 : 0) + (in.isBeaconBase() ? 6 : 0))
        ));
        // Round heartCoreHalfHearts to even number for crisp whole-heart bonuses
        heartCoreHalfHearts = (heartCoreHalfHearts / 2) * 2;
        int torsoHalfHearts = Math.max(2, Math.min(8, 2 + tier + (h >= 5.0f ? 1 : 0)));
        int limbHalfHearts = Math.max(1, Math.min(3, 1 + (tier >= 2 ? 1 : 0) + (tier >= 4 ? 1 : 0)));

        double torsoArmor = Math.min(11.0, 1.5 + Math.sqrt(h) * 1.6 + tier * 1.1);
        double limbArmor = Math.min(3.2, 0.5 + Math.sqrt(h) * 0.45 + tier * 0.35);
        double toughness = tier >= 2 ? Math.min(4.0, (tier - 1) * 1.0 + (r >= 50 ? 1.0 : 0.0)) : 0.0;
        double armDmg = Math.min(8.5, 2.0 + Math.sqrt(h) * 0.9 + tier * 0.9);
        double armSpd = h > 8.0f ? -0.15 : (in.flammable() ? 0.2 : 0.05);
        float mineMult = Math.min(3.5f, 1.15f + tier * 0.45f + Math.min(0.6f, in.lightEmission() * 0.04f));
        double legSpd = h < 2.0f ? 0.015 : (h > 12.0f ? 0.0 : 0.008);
        float legJump = in.jumpFactor() > 1.0f ? 0.20f : (h < 1.5f ? 0.04f : 0.0f);
        float fallRed = in.flammable() ? 0.12f : 0.02f;
        double kbRes = Math.min(0.25, tier * 0.05 + (r >= 20 ? 0.05 : 0.0));

        String cat = switch (tier) {
            case 4 -> "Mythic";
            case 3 -> "Heavy";
            case 2 -> "Reinforced";
            case 1 -> "Mineral";
            default -> in.flammable() ? "Organic" : "Composite";
        };

        return new BlockProfile(
                cat, heartCoreHalfHearts, torsoHalfHearts, limbHalfHearts,
                torsoArmor, limbArmor, toughness, armDmg, armSpd, mineMult, tier,
                legSpd, legJump, fallRed, kbRes, traits
        );
    }

    public static BlockEvaluationSummary summarize(BodyState state) {
        BlockProfile mainArm = evaluate(state.getBlock(BodySlot.MAIN_ARM));
        BlockProfile torso = evaluate(state.getBlock(BodySlot.TORSO));
        BlockProfile offArm = evaluate(state.getBlock(BodySlot.OFF_ARM));
        BlockProfile heart = evaluate(state.getBlock(BodySlot.HEART));
        BlockProfile leftLeg = evaluate(state.getBlock(BodySlot.LEFT_LEG));
        BlockProfile rightLeg = evaluate(state.getBlock(BodySlot.RIGHT_LEG));

        String[] ids = new String[BodyState.SLOT_COUNT];
        for (BodySlot slot : BodySlot.values()) {
            Block b = state.getBlock(slot);
            ResourceLocation rl = ForgeRegistries.BLOCKS.getKey(b);
            ids[slot.index()] = b == Blocks.AIR || rl == null ? "" : rl.toString();
        }
        return summarizeProfiles(mainArm, torso, offArm, heart, leftLeg, rightLeg, ids);
    }

    public static BlockEvaluationSummary summarizeProfiles(
            BlockProfile mainArm,
            BlockProfile torso,
            BlockProfile offArm,
            BlockProfile heart,
            BlockProfile leftLeg,
            BlockProfile rightLeg,
            String[] slotIds
    ) {
        boolean hasMain = !slotIds[BodySlot.MAIN_ARM.index()].isEmpty();
        boolean hasTorso = !slotIds[BodySlot.TORSO.index()].isEmpty();
        boolean hasOff = !slotIds[BodySlot.OFF_ARM.index()].isEmpty();
        boolean hasHeart = !slotIds[BodySlot.HEART.index()].isEmpty();
        boolean hasLeftLeg = !slotIds[BodySlot.LEFT_LEG.index()].isEmpty();
        boolean hasRightLeg = !slotIds[BodySlot.RIGHT_LEG.index()].isEmpty();

        boolean justHead = !hasTorso && !hasLeftLeg && !hasRightLeg;

        double maxHp = BlockEvaluationSummary.BASE_HEAD_HEALTH;
        if (hasTorso) maxHp += torso.torsoHalfHearts();
        if (hasMain) maxHp += mainArm.limbHalfHearts();
        if (hasOff) maxHp += offArm.limbHalfHearts();
        if (hasLeftLeg) maxHp += leftLeg.limbHalfHearts();
        if (hasRightLeg) maxHp += rightLeg.limbHalfHearts();
        if (hasHeart) maxHp += heart.heartCoreHalfHearts();

        // Check full-body set synergy across the 5 structural slots
        String synergyName = "Mixed Build";
        if (justHead && !hasMain && !hasOff && !hasHeart) {
            synergyName = "Rolling Head";
        } else if (hasMain && hasTorso && hasOff && hasLeftLeg && hasRightLeg) {
            String baseId = slotIds[BodySlot.TORSO.index()];
            boolean allExactSame = baseId.equals(slotIds[BodySlot.MAIN_ARM.index()])
                    && baseId.equals(slotIds[BodySlot.OFF_ARM.index()])
                    && baseId.equals(slotIds[BodySlot.LEFT_LEG.index()])
                    && baseId.equals(slotIds[BodySlot.RIGHT_LEG.index()]);
            if (allExactSame) {
                maxHp += 2.0; // +1 bonus heart for unified body!
                synergyName = "Pure " + torso.categoryLabel() + " Vessel (+1 Heart)";
                if (hasHeart && baseId.equals(slotIds[BodySlot.HEART.index()])) {
                    maxHp += 2.0; // +1 more bonus heart if Heart matches too!
                    synergyName = "Ascended " + torso.categoryLabel() + " Avatar (+2 Hearts)";
                }
            }
        } else if (justHead) {
            synergyName = "Head + Core";
        }

        double armor = (hasTorso ? torso.torsoArmor() : 0.0)
                + (hasMain ? mainArm.limbArmor() * 0.6 : 0.0)
                + (hasOff ? offArm.limbArmor() : 0.0)
                + (hasLeftLeg ? leftLeg.limbArmor() * 0.7 : 0.0)
                + (hasRightLeg ? rightLeg.limbArmor() * 0.7 : 0.0);

        double toughness = (hasTorso ? torso.toughness() : 0.0)
                + (hasOff ? offArm.toughness() * 0.5 : 0.0)
                + (hasHeart ? heart.toughness() * 0.5 : 0.0);

        double attackDamage = hasMain ? mainArm.armAttackDamage() : 0.0;
        if (hasOff) attackDamage += offArm.armAttackDamage() * 0.2;
        if (hasHeart && heart.hasTrait(BlockTrait.EXPLOSIVE_CORE)) attackDamage += 1.0;

        double attackSpeedBonus = hasMain ? mainArm.armAttackSpeed() : -0.25;

        double moveSpeedBonus = 0.0;
        if (!hasLeftLeg && !hasRightLeg) {
            moveSpeedBonus = -0.015; // rolling head moves slightly slower until you attach legs
        } else {
            if (hasLeftLeg) moveSpeedBonus += leftLeg.legSpeedBonus();
            if (hasRightLeg) moveSpeedBonus += rightLeg.legSpeedBonus();
            if (hasLeftLeg ^ hasRightLeg) {
                moveSpeedBonus -= 0.010; // hopping on one leg!
            }
        }

        float jumpBoost = ((hasLeftLeg ? leftLeg.legJumpBoost() : 0.0f) + (hasRightLeg ? rightLeg.legJumpBoost() : 0.0f)) * 0.5f;
        float fallReduction = (hasLeftLeg ? leftLeg.fallDamageReduction() : 0.0f)
                + (hasRightLeg ? rightLeg.fallDamageReduction() : 0.0f)
                + (hasTorso ? torso.fallDamageReduction() * 0.4f : 0.0f)
                + (hasOff ? offArm.fallDamageReduction() * 0.3f : 0.0f);

        double kbResist = (hasTorso ? torso.knockbackResist() : 0.0)
                + (hasOff ? offArm.knockbackResist() * 0.6 : 0.0)
                + (hasLeftLeg ? leftLeg.knockbackResist() * 0.5 : 0.0)
                + (hasRightLeg ? rightLeg.knockbackResist() * 0.5 : 0.0);

        float miningMult = hasMain ? mainArm.miningSpeedMultiplier() : 0.65f;
        int miningTier = hasMain ? mainArm.miningHarvestTier() : 0;

        EnumSet<BlockTrait> active = EnumSet.noneOf(BlockTrait.class);
        if (hasMain) active.addAll(mainArm.traits());
        if (hasTorso) active.addAll(torso.traits());
        if (hasOff) active.addAll(offArm.traits());
        if (hasHeart) active.addAll(heart.traits());
        if (hasLeftLeg) active.addAll(leftLeg.traits());
        if (hasRightLeg) active.addAll(rightLeg.traits());

        float stepBonus = (hasLeftLeg && hasRightLeg && active.contains(BlockTrait.HEAVY_SLAM)) ? 0.5f : 0.0f;

        return new BlockEvaluationSummary(
                maxHp, armor, toughness, attackDamage, attackSpeedBonus,
                moveSpeedBonus, jumpBoost, fallReduction, kbResist,
                stepBonus, miningMult, miningTier, active, synergyName
        );
    }
}
