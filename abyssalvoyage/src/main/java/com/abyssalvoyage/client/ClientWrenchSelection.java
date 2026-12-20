package com.abyssalvoyage.client;

import net.minecraft.core.BlockPos;

public final class ClientWrenchSelection {
    private static BlockPos cornerA = null;
    private static BlockPos cornerB = null;

    private ClientWrenchSelection() {}

    public static void onBlockClick(BlockPos pos, boolean shift) {
        if (shift) return;
        if (cornerA == null || cornerB != null) {
            cornerA = pos;
            cornerB = null;
        } else {
            cornerB = pos;
        }
    }

    public static void setBounds(BlockPos a, BlockPos b) {
        cornerA = a;
        cornerB = b;
    }

    public static void clear() {
        cornerA = null;
        cornerB = null;
    }

    public static BlockPos getCornerA() { return cornerA; }
    public static BlockPos getCornerB() { return cornerB; }
}
