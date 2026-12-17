package com.toonphysics.core;

import java.util.Arrays;

/**
 * Classifies 16x16 palette-indexed freehand doodles into living entities or walkable portals,
 * and supplies crisp hand-crafted 16x16 stencil presets.
 */
public final class ShapeRecognizer {
    public static final int SIZE = 16;
    public static final int PIXEL_COUNT = SIZE * SIZE;

    // 0 = transparent, 1..8 = ink-and-cel studio palette (ARGB)
    public static final int[] PALETTE_ARGB = new int[]{
            0x00000000, // 0 empty
            0xFF18161C, // 1 deep ink
            0xFFF7F1E1, // 2 warm cream
            0xFFE03131, // 3 vermilion red
            0xFF1D4ED8, // 4 cobalt blue
            0xFFFFBC12, // 5 marigold gold
            0xFF16A34A, // 6 emerald green
            0xFF9C6644, // 7 hardwood brown
            0xFF64748B  // 8 slate steel
    };

    public static final String[] PALETTE_NAMES = new String[]{
            "Eraser", "Ink", "Cream", "Red", "Cobalt", "Gold", "Green", "Wood", "Steel"
    };

    private ShapeRecognizer() {}

    public record Detection(DoodleKind kind, String reason) {}

    public static byte[] normalize(byte[] raw) {
        byte[] out = new byte[PIXEL_COUNT];
        if (raw == null) return out;
        int n = Math.min(raw.length, PIXEL_COUNT);
        for (int i = 0; i < n; i++) {
            int v = raw[i] & 0xFF;
            out[i] = (byte) (v < PALETTE_ARGB.length ? v : 1);
        }
        return out;
    }

    public static boolean isEmpty(byte[] pixels) {
        if (pixels == null) return true;
        for (int i = 0; i < Math.min(pixels.length, PIXEL_COUNT); i++) {
            if (pixels[i] != 0) return false;
        }
        return true;
    }

    public static int argbFor(byte index) {
        int i = index & 0xFF;
        return i < PALETTE_ARGB.length ? PALETTE_ARGB[i] : PALETTE_ARGB[1];
    }

    public static int abgrFor(byte index) {
        int argb = argbFor(index);
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    public static Detection classify(byte[] raw) {
        byte[] p = normalize(raw);
        int minX = SIZE, maxX = -1, minY = SIZE, maxY = -1;
        int filled = 0;
        int inkCount = 0;
        int woodCount = 0;
        int goldCount = 0;
        int steelCount = 0;
        int topHalf = 0;
        int bottomHalf = 0;
        int leftEdge = 0;
        int rightEdge = 0;
        int topEdge = 0;
        int bottomEdge = 0;
        int centerHollow = 0;
        int centerTotal = 0;
        int horizontalRuns = 0;

        for (int y = 0; y < SIZE; y++) {
            int prev = 0;
            for (int x = 0; x < SIZE; x++) {
                int v = p[y * SIZE + x] & 0xFF;
                if (v != 0) {
                    filled++;
                    if (v == 1) inkCount++;
                    if (v == 7) woodCount++;
                    if (v == 5) goldCount++;
                    if (v == 8) steelCount++;
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                    if (prev == 0) horizontalRuns++;
                }
                prev = v;
            }
        }
        if (filled < 6) {
            return new Detection(DoodleKind.CREATURE, "Small sketch -> buddy");
        }

        int bw = maxX - minX + 1;
        int bh = maxY - minY + 1;
        float aspect = (float) bw / Math.max(1, bh);
        float fillRatio = (float) filled / (bw * bh);
        int midY = minY + bh / 2;

        int symMatches = 0;
        int symTotal = 0;
        int topCornersEmpty = 0;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                boolean on = p[y * SIZE + x] != 0;
                if (on) {
                    if (y < midY) topHalf++;
                    else bottomHalf++;
                    if (x <= minX + 1) leftEdge++;
                    if (x >= maxX - 1) rightEdge++;
                    if (y <= minY + 1) topEdge++;
                    if (y >= maxY - 1) bottomEdge++;
                }
                int mx = maxX - (x - minX);
                boolean mon = p[y * SIZE + mx] != 0;
                if (on || mon) {
                    symTotal++;
                    if (on == mon) symMatches++;
                }
                if (x >= minX + bw / 4 && x <= maxX - bw / 4 && y >= minY + bh / 4 && y <= maxY - bh / 4) {
                    centerTotal++;
                    if (!on) centerHollow++;
                }
            }
        }
        if (p[minY * SIZE + minX] == 0) topCornersEmpty++;
        if (p[minY * SIZE + maxX] == 0) topCornersEmpty++;

        float symmetry = symTotal == 0 ? 0.0F : (float) symMatches / symTotal;
        float hollowRatio = centerTotal == 0 ? 0.0F : (float) centerHollow / centerTotal;
        float inkShare = (float) inkCount / filled;
        float woodShare = (float) woodCount / filled;
        float steelShare = (float) steelCount / filled;
        float topToBottom = (float) topHalf / Math.max(1, bottomHalf);

        // Tall rectangular wooden/framed shape with optional gold knob -> Door
        if (aspect <= 0.86F && bh >= 8 && (woodShare >= 0.25F
                || (fillRatio > 0.62F && goldCount >= 1 && topCornersEmpty == 0)
                || (hollowRatio > 0.45F && leftEdge >= bh * 1.2F && rightEdge >= bh * 1.2F && topCornersEmpty == 0))) {
            return new Detection(DoodleKind.DOOR, "Tall frame -> Painted Door");
        }

        // Dark round shape with small narrow fuse on top -> Bomb
        if (aspect >= 0.65F && aspect <= 1.25F && bw >= 6 && bh >= 7 && inkShare >= 0.55F
                && topToBottom < 0.72F && topEdge <= bw * 0.95F) {
            return new Detection(DoodleKind.BOMB, "Round dark sphere + fuse -> Bomb");
        }

        // Wide coiled spring (strong top & bottom plates, hollow zig-zag center) -> Spring
        if (bw >= 7 && bh >= 5 && hollowRatio >= 0.30F && topEdge >= bw * 1.35F
                && bottomEdge >= bw * 1.35F && horizontalRuns >= bh * 1.05F) {
            return new Detection(DoodleKind.SPRING, "Coiled rows -> Bouncy Spring");
        }

        // Top-heavy wide steel silhouette -> Anvil
        if (aspect >= 1.05F && bw >= 8 && (steelShare >= 0.42F
                || (topToBottom >= 1.15F && symmetry >= 0.78F && fillRatio >= 0.48F && bottomEdge >= bw * 1.25F))) {
            return new Detection(DoodleKind.ANVIL, "Wide heavy silhouette -> ACME Anvil");
        }

        // Hollow archway or solid dark rounded cave mouth resting on the ground -> Tunnel
        boolean archOutline = bw >= 8 && bh >= 8 && leftEdge >= bh * 1.05F && rightEdge >= bh * 1.05F
                && topEdge >= bw * 0.85F && hollowRatio >= 0.35F && bottomEdge < topEdge * 0.65F;
        boolean darkArch = bw >= 9 && bh >= 8 && inkShare >= 0.52F && fillRatio >= 0.55F
                && symmetry >= 0.75F && topCornersEmpty >= 1 && bottomEdge >= bw * 1.65F && topEdge >= bw * 0.90F;
        if (archOutline || darkArch) {
            return new Detection(DoodleKind.TUNNEL, "Arched opening -> Painted Tunnel");
        }

        return new Detection(DoodleKind.CREATURE, "Freehand doodle -> Living Buddy");
    }

    public static byte[] stencil(DoodleKind kind) {
        return switch (kind) {
            case TUNNEL -> stencilTunnel();
            case DOOR -> stencilDoor();
            case ANVIL -> stencilAnvil();
            case SPRING -> stencilSpring();
            case BOMB -> stencilBomb();
            case CREATURE -> stencilCreature();
        };
    }

    private static byte[] parseRows(String[] rows) {
        byte[] p = new byte[PIXEL_COUNT];
        Arrays.fill(p, (byte) 0);
        for (int y = 0; y < Math.min(SIZE, rows.length); y++) {
            String r = rows[y];
            for (int x = 0; x < Math.min(SIZE, r.length()); x++) {
                p[y * SIZE + x] = switch (r.charAt(x)) {
                    case 'K' -> 1;
                    case 'W' -> 2;
                    case 'R' -> 3;
                    case 'B' -> 4;
                    case 'G' -> 5;
                    case 'E' -> 6;
                    case 'O' -> 7;
                    case 'S' -> 8;
                    default -> 0;
                };
            }
        }
        return p;
    }

    public static byte[] stencilTunnel() {
        return parseRows(new String[]{
                "....KKKKKKKK....",
                "..KKSSSSSSSSKK..",
                ".KSSKKKKKKKKSSK.",
                ".KSKKKKKKKKKKSK.",
                "KSKKKKKKKKKKKKSK",
                "KSKKKBBKKBBKKKSK",
                "KSKKBKKKKKKBKKSK",
                "KSKKBKKBBKKBKKSK",
                "KSKKKKKKKKKKKKSK",
                "KSKKKKKKKKKKKKSK",
                "KSKKKKWKKWKKKKSK",
                "KSKKKWOOKOWKKKSK",
                "KSKKWKKKKKKWKKSK",
                "KSKKWOOOOOOWKKSK",
                "KSKWKKKKKKKKWKSK",
                "KSKWOOOOOOOOWKSK"
        });
    }

    public static byte[] stencilDoor() {
        return parseRows(new String[]{
                "...KKKKKKKKKK...",
                "...KBBBBBBBBK...",
                "...KBOOOOOOBK...",
                "...KBOWWWWOBK...",
                "...KBOOWBWOBK...",
                "...KBOWWWWOBK...",
                "...KBOOOOOOBK...",
                "...KSSOOOOOOBK..",
                "...KBOOOOOOBK...",
                "...KBOOOOOGGBK..",
                "...KBOOOOOGGBK..",
                "...KBOOOOOOBK...",
                "...KSSOOOOOOBK..",
                "...KBOOOOOOBK...",
                "...KBOOOOOOBK...",
                "...KKKKKKKKKK..."
        });
    }

    public static byte[] stencilCreature() {
        return parseRows(new String[]{
                "....KKKKKKKK....",
                "...KBBBBBBBBK...",
                "..KBBWWWWWWBBK..",
                "..KBWKWWWWKWK...",
                "..KBWKWWWWKWKB..",
                "..KBBWWWWWWBBK..",
                "..KBBKWWWWKBBK..",
                "..KBBBKKKKBBBK..",
                "...KKKKKKKKKK...",
                "...KRRRRRRRRK...",
                "..KRRGGRRGGRRK..",
                "..KRRRRRRRRRRK..",
                "..KRRRRRRRRRRK..",
                "...KKKKKKKKKK...",
                "....KWWKKWWK....",
                "....KKK..KKK...."
        });
    }

    public static byte[] stencilAnvil() {
        return parseRows(new String[]{
                "................",
                "................",
                ".KKKKKKKKKKKKKK.",
                "KSSSSSSSSSSSSSSK",
                "KSSWWWWWWWWWSSSK",
                ".KKSSSSSSSSSSSK.",
                "...KKSSSSSSSK...",
                ".....KSSSSSK....",
                ".....KSSSSSK....",
                "....KSSSSSSSK...",
                "...KSSSSSSSSSK..",
                "..KSSSSSSSSSSSK.",
                "..KKKKKKKKKKKKK.",
                "................",
                "................",
                "................"
        });
    }

    public static byte[] stencilSpring() {
        return parseRows(new String[]{
                "................",
                "..KKKKKKKKKKKK..",
                ".KRRRRRRRRRRRRK.",
                "..KKKKKKKKKKKK..",
                "....KSS....SSK..",
                "......KSSSSK....",
                "...KSS......SSK.",
                "......KSSSSK....",
                "...KSS......SSK.",
                "......KSSSSK....",
                "...KSS......SSK.",
                "..KKKKKKKKKKKK..",
                ".KGGGGGGGGGGGGK.",
                "..KKKKKKKKKKKK..",
                "................",
                "................"
        });
    }

    public static byte[] stencilBomb() {
        return parseRows(new String[]{
                "..........GRG...",
                ".........KOOK...",
                "........KO......",
                "......KKKKK.....",
                ".....KSSSSSK....",
                "....KKKKKKKKK...",
                "...KKWKKKKKKK...",
                "..KKWWKKKKKKKK..",
                "..KKWKKKKKKKKK..",
                "..KKKKKKKKKKKK..",
                "..KKKKKKKKKKKK..",
                "..KKKKKRRKKKKK..",
                "...KKKKKKKKKK...",
                "....KKKKKKKK....",
                ".....KKKKKK.....",
                "................"
        });
    }
}
