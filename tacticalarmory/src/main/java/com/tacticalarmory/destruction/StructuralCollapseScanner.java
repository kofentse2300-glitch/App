package com.tacticalarmory.destruction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

public final class StructuralCollapseScanner {
    public record GridPos(int x, int y, int z) {
        public GridPos offset(int dx, int dy, int dz) {
            return new GridPos(x + dx, y + dy, z + dz);
        }
    }

    private StructuralCollapseScanner() {}

    /**
     * Finds the collapsing anchor block plus all connected structural blocks resting on top of it
     * (BFS upward and laterally for upper overhangs) so the whole supported assembly falls as one rigid unit.
     */
    public static List<GridPos> collectSupportedCluster(
            GridPos anchor,
            int maxBlocks,
            Predicate<GridPos> isCollapsible) {
        List<GridPos> result = new ArrayList<>();
        Set<GridPos> visited = new HashSet<>();
        Queue<GridPos> queue = new ArrayDeque<>();

        if (!isCollapsible.test(anchor)) {
            return result;
        }
        queue.add(anchor);
        visited.add(anchor);

        while (!queue.isEmpty() && result.size() < maxBlocks) {
            GridPos cur = queue.poll();
            result.add(cur);

            // Always pull blocks resting directly above cur
            GridPos up = cur.offset(0, 1, 0);
            if (!visited.contains(up) && isCollapsible.test(up)) {
                visited.add(up);
                queue.add(up);
            }

            // For blocks above the anchor level, also include directly attached horizontal neighbors
            // so roofs, lintels, and wall tops fall together as one solid structure!
            if (cur.y() > anchor.y()) {
                int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] d : dirs) {
                    GridPos side = cur.offset(d[0], 0, d[1]);
                    if (!visited.contains(side) && Math.abs(side.x() - anchor.x()) <= 4
                            && Math.abs(side.z() - anchor.z()) <= 4 && isCollapsible.test(side)) {
                        visited.add(side);
                        queue.add(side);
                    }
                }
            }
        }
        return result;
    }
}
