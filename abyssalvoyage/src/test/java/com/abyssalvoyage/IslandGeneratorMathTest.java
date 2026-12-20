package com.abyssalvoyage.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IslandGeneratorMathTest {
    @Test
    void centerSpawnIsDryIslandWithThreeOakTrees() {
        assertTrue(IslandGeneratorMath.isOnIsland(0, 0));
        assertTrue(IslandGeneratorMath.spawnSurfaceY() > IslandGeneratorMath.SEA_LEVEL);
        assertEquals(3, IslandGeneratorMath.OAK_TREE_ANCHORS.length);
        for (int[] tree : IslandGeneratorMath.OAK_TREE_ANCHORS) {
            assertTrue(IslandGeneratorMath.isOnIsland(tree[0], tree[1]), "Oak tree must rest on dry island land");
        }
    }

    @Test
    void farOceanIsAlwaysVeryDeepWater() {
        int[][] samples = {{100, 0}, {-250, 400}, {1000, -1000}, {0, 80}};
        for (int[] p : samples) {
            int floor = IslandGeneratorMath.surfaceHeightAt(p[0], p[1]);
            assertFalse(IslandGeneratorMath.isOnIsland(p[0], p[1]));
            assertTrue(IslandGeneratorMath.SEA_LEVEL - floor >= 100,
                    "Expected deep ocean (>=100 blocks deep), got " + (IslandGeneratorMath.SEA_LEVEL - floor));
        }
    }
}
