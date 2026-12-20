package com.deepwake.worldgen;

import com.deepwake.core.IslandGeneratorMath;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Generates an endless, ultra-deep ocean world (water depth ~115 blocks down to Y=-54)
 * with exactly ONE small starter island centered at (0, 0) carrying exactly 3 oak trees.
 */
public class OceanWorldChunkGenerator extends ChunkGenerator {
    public static final Codec<OceanWorldChunkGenerator> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
            ).apply(instance, OceanWorldChunkGenerator::new));

    public OceanWorldChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // No caves — solid bedrock floor beneath the deep ocean basin.
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
        // Surface strata are already laid deterministically inside fillFromNoise.
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        // Dynamic pelagic mobs spawn through OceanWorldEvents.
    }

    @Override
    public int getGenDepth() {
        return IslandGeneratorMath.GEN_DEPTH;
    }

    @Override
    public int getSeaLevel() {
        return IslandGeneratorMath.SEA_LEVEL;
    }

    @Override
    public int getMinY() {
        return IslandGeneratorMath.MIN_Y;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState randomState,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> {
            generateChunk(chunk);
            return chunk;
        }, executor);
    }

    private void generateChunk(ChunkAccess chunk) {
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState deepslate = Blocks.DEEPSLATE.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState gravel = Blocks.GRAVEL.defaultBlockState();
        BlockState sand = Blocks.SAND.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState kelp = Blocks.KELP_PLANT.defaultBlockState();
        BlockState seagrass = Blocks.SEAGRASS.defaultBlockState();

        for (int dx = 0; dx < 16; dx++) {
            int wx = baseX + dx;
            for (int dz = 0; dz < 16; dz++) {
                int wz = baseZ + dz;
                int surfY = IslandGeneratorMath.surfaceHeightAt(wx, wz);
                boolean islandColumn = surfY >= IslandGeneratorMath.SEA_LEVEL;

                for (int y = getMinY(); y <= Math.max(surfY, getSeaLevel()); y++) {
                    mpos.set(dx, y, dz);
                    if (y == getMinY()) {
                        chunk.setBlockState(mpos, bedrock, false);
                    } else if (y <= surfY) {
                        if (islandColumn) {
                            if (y == surfY) {
                                boolean beach = surfY <= IslandGeneratorMath.SEA_LEVEL + 2;
                                chunk.setBlockState(mpos, beach ? sand : grass, false);
                            } else if (y >= surfY - 3) {
                                boolean beach = surfY <= IslandGeneratorMath.SEA_LEVEL + 2;
                                chunk.setBlockState(mpos, beach ? sand : dirt, false);
                            } else if (y >= 0) {
                                chunk.setBlockState(mpos, stone, false);
                            } else {
                                chunk.setBlockState(mpos, deepslate, false);
                            }
                        } else {
                            if (y == surfY) {
                                int hash = Math.floorMod(wx * 734287 + wz * 912931, 100);
                                chunk.setBlockState(mpos, hash < 38 ? sand : (hash < 72 ? gravel : deepslate), false);
                            } else if (y >= surfY - 2) {
                                chunk.setBlockState(mpos, gravel, false);
                            } else {
                                chunk.setBlockState(mpos, deepslate, false);
                            }
                        }
                    } else if (y <= getSeaLevel()) {
                        chunk.setBlockState(mpos, water, false);
                    }
                }

                // Sparse seabed flora far below the surface for visual depth when diving
                if (!islandColumn && surfY < getSeaLevel() - 12) {
                    int h = Math.floorMod(wx * 31337 ^ wz * 97151, 97);
                    if (h == 0 && surfY + 1 < getSeaLevel()) {
                        int kTop = Math.min(getSeaLevel() - 12, surfY + 8 + Math.floorMod(wx + wz, 9));
                        for (int ky = surfY + 1; ky <= kTop; ky++) {
                            mpos.set(dx, ky, dz);
                            chunk.setBlockState(mpos, kelp, false);
                        }
                    } else if (h < 5 && surfY + 1 < getSeaLevel()) {
                        mpos.set(dx, surfY + 1, dz);
                        chunk.setBlockState(mpos, seagrass, false);
                    }
                }
            }
        }

        // Place the island's EXACT 3 oak trees deterministically across chunk boundaries
        for (int i = 0; i < IslandGeneratorMath.OAK_TREE_ANCHORS.length; i++) {
            int tx = IslandGeneratorMath.OAK_TREE_ANCHORS[i][0];
            int tz = IslandGeneratorMath.OAK_TREE_ANCHORS[i][1];
            int groundY = IslandGeneratorMath.surfaceHeightAt(tx, tz);
            if (groundY >= IslandGeneratorMath.SEA_LEVEL) {
                placeOakTreeInChunk(chunk, baseX, baseZ, tx, groundY, tz, 5 + (i % 2));
            }
        }
    }

    private void placeOakTreeInChunk(ChunkAccess chunk, int chunkBaseX, int chunkBaseZ, int wx, int groundY, int wz, int height) {
        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState();
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        // Leaves canopy (layered diamond/rounded oak crown)
        for (int ly = groundY + height - 2; ly <= groundY + height + 1; ly++) {
            int dy = ly - (groundY + height - 2);
            int radius = (dy == 3) ? 1 : (dy == 2 ? 1 : 2);
            for (int ox = -radius; ox <= radius; ox++) {
                for (int oz = -radius; oz <= radius; oz++) {
                    if (Math.abs(ox) == radius && Math.abs(oz) == radius && (dy >= 2 || ((ox + oz + ly) & 1) == 0)) {
                        continue;
                    }
                    int px = wx + ox;
                    int pz = wz + oz;
                    int lx = px - chunkBaseX;
                    int lz = pz - chunkBaseZ;
                    if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16) {
                        mpos.set(lx, ly, lz);
                        if (chunk.getBlockState(mpos).isAir()) {
                            chunk.setBlockState(mpos, leaves, false);
                        }
                    }
                }
            }
        }

        // Solid choppable oak trunk
        int tx = wx - chunkBaseX;
        int tz = wz - chunkBaseZ;
        if (tx >= 0 && tx < 16 && tz >= 0 && tz < 16) {
            for (int y = groundY + 1; y <= groundY + height; y++) {
                mpos.set(tx, y, tz);
                chunk.setBlockState(mpos, log, false);
            }
        }
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        int surf = IslandGeneratorMath.surfaceHeightAt(x, z);
        if (type == Heightmap.Types.OCEAN_FLOOR_WG || type == Heightmap.Types.OCEAN_FLOOR) {
            return surf + 1;
        }
        return Math.max(surf, getSeaLevel()) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        int surf = IslandGeneratorMath.surfaceHeightAt(x, z);
        int top = Math.max(surf, getSeaLevel());
        int totalHeight = level.getHeight();
        BlockState[] states = new BlockState[totalHeight];
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        for (int i = 0; i < totalHeight; i++) {
            int y = level.getMinBuildHeight() + i;
            if (y <= surf) states[i] = stone;
            else if (y <= top) states[i] = water;
            else states[i] = air;
        }
        return new NoiseColumn(level.getMinBuildHeight(), states);
    }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState randomState, BlockPos pos) {
        list.add("Deepwake Ocean Basin floorY=" + IslandGeneratorMath.oceanFloorY(pos.getX(), pos.getZ())
                + " island=" + IslandGeneratorMath.isOnIsland(pos.getX(), pos.getZ()));
    }
}
