package dev.saint.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Stream;

/** Builds the world straight from Sites: no noise settings, no vanilla structures. */
public class SaintGenerator extends ChunkGenerator {
    public static final Codec<SaintGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.getBiomeSource())
    ).apply(i, SaintGenerator::new));

    public SaintGenerator(BiomeSource source) {
        super(source);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        return ChunkGeneratorStructureState.createForFlat(random, seed, this.getBiomeSource(), Stream.empty());
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
    }

    @Override
    public int getGenDepth() {
        return 384;
    }

    @Override
    public int getSeaLevel() {
        return Sites.SEA;
    }

    @Override
    public int getMinY() {
        return -64;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        int h = Sites.height(x, z);
        boolean fluid = type == Heightmap.Types.WORLD_SURFACE || type == Heightmap.Types.WORLD_SURFACE_WG || type == Heightmap.Types.MOTION_BLOCKING;
        return (fluid ? Math.max(h, isHell(x, z) ? Sites.LAVA : Sites.SEA) : h) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        return new NoiseColumn(level.getMinBuildHeight(), new BlockState[0]);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
    }

    static boolean isHell(int x, int z) {
        return Sites.nearestRegion(x, z) == Sites.Region.HELL && Sites.dist(x, z, 0, -Sites.D) < 340
                || Sites.dist(x, z, Sites.OLD_HELL[0], Sites.OLD_HELL[1]) < 120;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> {
            fill(chunk);
            Builder.generate(chunk);
            return chunk;
        }, Util.backgroundExecutor());
    }

    private static void fill(ChunkAccess chunk) {
        int minY = chunk.getMinBuildHeight();
        Heightmap ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockState stone = Blocks.STONE.defaultBlockState(), deep = Blocks.DEEPSLATE.defaultBlockState(), bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState(), lava = Blocks.LAVA.defaultBlockState();
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                int x = chunk.getPos().getMinBlockX() + lx, z = chunk.getPos().getMinBlockZ() + lz;
                int h = Sites.height(x, z);
                boolean hell = isHell(x, z);
                int fluidTop = hell ? Sites.LAVA : Sites.SEA;
                BlockState[] ts = Surface.pick(x, z, h);
                int maxY = Math.max(h, fluidTop);
                for (int y = minY; y <= maxY; y++) {
                    BlockState st;
                    if (y <= minY) st = bedrock;
                    else if (y <= h) st = y == h ? ts[0] : (y >= h - 3 ? ts[1] : (y < 0 ? deep : stone));
                    else st = hell ? lava : water;
                    LevelChunkSection sec = chunk.getSection(chunk.getSectionIndex(y));
                    sec.setBlockState(lx, y & 15, lz, st, false);
                }
                ocean.update(lx, h, lz, ts[0]);
                surface.update(lx, maxY, lz, maxY > h ? (hell ? lava : water) : ts[0]);
            }
    }
}
