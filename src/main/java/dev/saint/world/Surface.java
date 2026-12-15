package dev.saint.world;

import dev.saint.Reg;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Which blocks cover the ground where. */
final class Surface {
    private Surface() {
    }

    static BlockState[] pick(int x, int z, int h) {
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState();
        double n = Sites.rnd(x, z, 31);
        if (Sites.dist(x, z, Sites.ABYSS[0], Sites.ABYSS[1]) < 150) {
            BlockState s = n < 0.15 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
            return new BlockState[]{s, Blocks.DEEPSLATE.defaultBlockState()};
        }
        if (Sites.dist(x, z, Sites.OBSERVATORY[0], Sites.OBSERVATORY[1]) < 90)
            return new BlockState[]{h >= Sites.OBS_Y - 1 ? Reg.B.get("ancient_stone").get().defaultBlockState() : Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState()};
        Sites.Region r = Sites.nearestRegion(x, z);
        if (GenHell.is(x, z)) {
            BlockState top = n < 0.14 ? Blocks.BLACKSTONE.defaultBlockState() : n < 0.2 ? Blocks.SOUL_SOIL.defaultBlockState() : n < 0.24 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.NETHERRACK.defaultBlockState();
            return new BlockState[]{top, Blocks.NETHERRACK.defaultBlockState()};
        }
        double pr = Sites.dist(x, z, Sites.PEAK_CENTRE[0], Sites.PEAK_CENTRE[1]);
        if (r == Sites.Region.PEAKS && pr < 345) {
            if (h >= 140) return new BlockState[]{Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.STONE.defaultBlockState()};
            if (h >= 108) return new BlockState[]{n < 0.3 ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState()};
            return new BlockState[]{grass, dirt};
        }
        if (Sites.dist(x, z, 0, Sites.D) < 340 && h < Sites.SEA + 3)
            return new BlockState[]{n < 0.2 ? Blocks.GRAVEL.defaultBlockState() : Blocks.SAND.defaultBlockState(), Blocks.SAND.defaultBlockState()};
        if (Sites.road(x, z) && Sites.kingdomAt(x, z) == null && h > Sites.SEA) return new BlockState[]{Blocks.DIRT_PATH.defaultBlockState(), dirt};
        if (r == Sites.Region.FOREST && n < 0.15) return new BlockState[]{Blocks.PODZOL.defaultBlockState(), dirt};
        return new BlockState[]{grass, dirt};
    }
}
