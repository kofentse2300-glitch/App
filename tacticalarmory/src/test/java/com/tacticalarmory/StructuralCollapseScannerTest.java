package com.tacticalarmory;

import com.tacticalarmory.destruction.StructuralCollapseScanner;
import com.tacticalarmory.destruction.StructuralCollapseScanner.GridPos;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

public class StructuralCollapseScannerTest {
    @Test
    void collectsWholeColumnAndConnectedOverhangAboveAnchor() {
        Set<GridPos> world = new HashSet<>();
        world.add(new GridPos(0, 0, 0)); // anchor shot down to 40%
        world.add(new GridPos(0, 1, 0));
        world.add(new GridPos(0, 2, 0));
        world.add(new GridPos(1, 2, 0)); // lintel resting on top
        world.add(new GridPos(-1, 2, 0)); // lintel left wing
        world.add(new GridPos(5, 0, 0)); // unrelated distant block

        List<GridPos> cluster = StructuralCollapseScanner.collectSupportedCluster(
                new GridPos(0, 0, 0), 64, world::contains);
        assertEquals(5, cluster.size());
        assertFalse(cluster.contains(new GridPos(5, 0, 0)));
    }
}
