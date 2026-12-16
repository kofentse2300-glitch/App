package dev.saint;

import dev.saint.block.ShapedBlock;
import dev.saint.world.RegionBiomeSource;
import dev.saint.world.SaintGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class Reg {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SaintFrontier.ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SaintFrontier.ID);
    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, SaintFrontier.ID);
    public static final RegistryObject<net.minecraft.world.effect.MobEffect> BLEED = EFFECTS.register("bleeding", dev.saint.combat.Bleed::new);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SaintFrontier.ID);
    public static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, SaintFrontier.ID);
    public static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraft.world.level.biome.BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, SaintFrontier.ID);

    public static final Map<String, RegistryObject<Block>> B = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> I = new LinkedHashMap<>();
    public static final List<RegistryObject<Item>> TAB_ITEMS = new ArrayList<>();

    public static final RegistryObject<com.mojang.serialization.Codec<SaintGenerator>> SAINT_GENERATOR = GENERATORS.register("saint", () -> SaintGenerator.CODEC);
    public static final RegistryObject<com.mojang.serialization.Codec<RegionBiomeSource>> REGION_SOURCE = BIOME_SOURCES.register("regions", () -> RegionBiomeSource.CODEC);

    // ---- blocks ----
    private static BlockBehaviour.Properties stone(MapColor c, int light) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(2.0f, 6.0f).sound(SoundType.STONE).lightLevel(s -> light);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> sup) {
        RegistryObject<Block> r = BLOCKS.register(name, sup);
        B.put(name, r);
        RegistryObject<Item> it = ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties()));
        I.put(name, it);
        TAB_ITEMS.add(it);
        return r;
    }

    private static RegistryObject<Block> full(String name, MapColor c, int light, SoundType snd) {
        return block(name, () -> new Block(stone(c, light).sound(snd)));
    }

    private static void family(String name, MapColor c, SoundType snd) {
        RegistryObject<Block> base = full(name, c, 0, snd);
        block(name + "_stairs", () -> new StairBlock(() -> base.get().defaultBlockState(), stone(c, 0).sound(snd)));
        block(name + "_slab", () -> new SlabBlock(stone(c, 0).sound(snd)));
    }

    static {
        family("marble", MapColor.QUARTZ, SoundType.STONE);
        family("marble_brick", MapColor.QUARTZ, SoundType.STONE);
        family("blue_roof", MapColor.LAPIS, SoundType.STONE);
        family("red_roof", MapColor.CRIMSON_NYLIUM, SoundType.STONE);
        family("dark_roof", MapColor.COLOR_BLACK, SoundType.DEEPSLATE_TILES);
        family("jade_roof", MapColor.EMERALD, SoundType.STONE);
        family("ice_stone", MapColor.ICE, SoundType.GLASS);
        family("weathered_wood", MapColor.WOOD, SoundType.WOOD);
        family("ancient_stone", MapColor.STONE, SoundType.DEEPSLATE_BRICKS);
        family("charred_wood", MapColor.COLOR_BLACK, SoundType.WOOD);
        family("dragon_scale", MapColor.COLOR_ORANGE, SoundType.NETHERITE_BLOCK);
        full("plaster", MapColor.SAND, 0, SoundType.STONE);
        full("timber", MapColor.COLOR_BROWN, 0, SoundType.WOOD);
        full("gold_trim", MapColor.GOLD, 0, SoundType.METAL);
        full("coral_stone", MapColor.TERRACOTTA_PINK, 0, SoundType.STONE);
        full("living_wood", MapColor.WOOD, 0, SoundType.WOOD);
        full("glow_leaf", MapColor.PLANT, 9, SoundType.GRASS);
        full("obsidian_tile", MapColor.COLOR_PURPLE, 0, SoundType.DEEPSLATE_TILES);
        full("ember_stone", MapColor.NETHER, 9, SoundType.STONE);
        full("rune_stone", MapColor.STONE, 7, SoundType.DEEPSLATE_BRICKS);
        full("rune_glow", MapColor.DIAMOND, 12, SoundType.AMETHYST);
        full("star_crystal", MapColor.DIAMOND, 15, SoundType.AMETHYST);
        full("lacquer", MapColor.COLOR_RED, 0, SoundType.WOOD);
        block("marble_pillar", () -> new ShapedBlock(stone(MapColor.QUARTZ, 0), Block.box(2, 0, 4, 14, 16, 12)));
        block("lacquer_pillar", () -> new ShapedBlock(stone(MapColor.COLOR_RED, 0).sound(SoundType.WOOD), Block.box(2, 0, 4, 14, 16, 12)));
        block("paper_lantern", () -> new ShapedBlock(stone(MapColor.COLOR_YELLOW, 15).sound(SoundType.LANTERN).noOcclusion(), Block.box(4, 1, 4, 12, 14, 12)));
        block("waypoint_shrine", () -> new dev.saint.block.WaypointBlock(stone(MapColor.DIAMOND, 12).sound(SoundType.AMETHYST).noOcclusion().strength(-1, 3600000)));
        block("rune_pedestal", () -> new dev.saint.block.PedestalBlock(stone(MapColor.STONE, 6).strength(-1, 3600000)));
        block("star_altar", () -> new dev.saint.block.AltarBlock(stone(MapColor.DIAMOND, 14).strength(-1, 3600000)));
    }

    // ---- items ----
    public static RegistryObject<Item> item(String name, Supplier<Item> sup) {
        RegistryObject<Item> r = ITEMS.register(name, sup);
        I.put(name, r);
        TAB_ITEMS.add(r);
        return r;
    }

    private static Item plain() {
        return new Item(new Item.Properties());
    }

    private static Item food(int nutrition, float sat) {
        return new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationMod(sat).alwaysEat().build()));
    }

    public static final RegistryObject<Item> STAR_STEEL = item("star_steel", () -> new dev.saint.item.StarSteel(new Item.Properties().stacksTo(1).fireResistant()));
    public static final RegistryObject<Item> GOLD_COIN = item("gold_coin", Reg::plain);
    public static final RegistryObject<Item> WIND_GLIDER = item("wind_glider", () -> new dev.saint.item.Glider(new Item.Properties().stacksTo(1).durability(600)));
    public static final RegistryObject<Item> WAYPOINT_SCROLL = item("waypoint_scroll", () -> new dev.saint.item.WaypointScroll(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> FISH_SCALE = item("fish_scale", Reg::plain);
    public static final RegistryObject<Item> DRAGON_SCALE = item("dragon_scale_item", Reg::plain);
    public static final RegistryObject<Item> ELF_LEAF = item("elf_leaf", Reg::plain);
    public static final RegistryObject<Item> ONI_COAL = item("oni_coal", Reg::plain);
    public static final RegistryObject<Item> STAR_SHARD = item("star_shard", Reg::plain);
    public static final RegistryObject<Item> RUNE_TABLET = item("rune_tablet", Reg::plain);
    public static final RegistryObject<Item> TIDE_SIGIL = item("tide_sigil", Reg::plain);
    public static final RegistryObject<Item> DRAGON_SIGIL = item("dragon_sigil", Reg::plain);
    public static final RegistryObject<Item> VERDANT_SIGIL = item("verdant_sigil", Reg::plain);
    public static final RegistryObject<Item> EMBER_SIGIL = item("ember_sigil", Reg::plain);
    public static final RegistryObject<Item> SCALY_GAUNTLET = item("scaly_gauntlet", Reg::plain);
    public static final RegistryObject<Item> DRAGON_HORN = item("dragon_horn", Reg::plain);
    public static final RegistryObject<Item> ONI_MASK = item("oni_mask", Reg::plain);
    public static final RegistryObject<Item> ELF_STEW = item("elf_stew", () -> food(8, 0.8f));
    public static final RegistryObject<Item> DOCKSIDE_GRILL = item("dockside_grill", () -> food(6, 0.7f));
    public static final RegistryObject<Item> DRAGON_JERKY = item("dragon_jerky", () -> food(5, 0.6f));
    public static final RegistryObject<Item> ONI_BUN = item("oni_bun", () -> food(7, 0.7f));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("saintfrontier", () -> CreativeModeTab.builder()
            .title(Component.literal("Saint Frontier"))
            .icon(() -> new ItemStack(STAR_STEEL.get()))
            .displayItems((params, out) -> TAB_ITEMS.forEach(r -> out.accept(r.get())))
            .build());

    private Reg() {
    }

    static void unused() {
        Shapes.empty();
    }
}
