package com.toonphysics.client.gui;

import com.toonphysics.client.ClientCartoonState;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.network.PlaceDoodleC2SPacket;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * Interactive 16x16 freehand pixel drawing canvas for the ACME Ink Brush.
 * Includes live shape auto-detection, stencil presets, mirror mode, undo,
 * and Cartoon Pocket Studio physics mode selection for painted tunnels & doors.
 */
public class SketchpadScreen extends Screen {
    private static final int CELL = 12;
    private static final int GRID_PX = ShapeRecognizer.SIZE * CELL; // 192x192

    private final BlockPos targetPos;
    private final Direction targetFace;
    private final byte[] pixels = new byte[ShapeRecognizer.PIXEL_COUNT];
    private final Deque<byte[]> undoStack = new ArrayDeque<>();

    private byte activeColor = 1; // deep ink
    private boolean mirrorX = false;
    private DoodleKind forcedKind = null; // null = Auto-Detect
    private PocketPhysicsMode physicsMode = PocketPhysicsMode.BOUNCY_LOW_G;
    private ShapeRecognizer.Detection detection = new ShapeRecognizer.Detection(DoodleKind.CREATURE, "Freehand");

    private int panelX, panelY, panelW = 396, panelH = 264;
    private int gridX, gridY;
    private boolean strokeRecorded = false;

    public SketchpadScreen(BlockPos pos, Direction face) {
        super(Component.translatable("screen.toonphysics.sketchpad"));
        this.targetPos = pos;
        this.targetFace = face;
        if (ClientCartoonState.lastSketchPixels != null && ClientCartoonState.lastSketchPixels.length == ShapeRecognizer.PIXEL_COUNT) {
            System.arraycopy(ClientCartoonState.lastSketchPixels, 0, pixels, 0, pixels.length);
        } else {
            System.arraycopy(ShapeRecognizer.stencilTunnel(), 0, pixels, 0, pixels.length);
        }
        recomputeDetection();
    }

    private void recomputeDetection() {
        this.detection = ShapeRecognizer.classify(pixels);
    }

    private void pushUndo() {
        if (undoStack.size() >= 20) undoStack.removeLast();
        undoStack.addFirst(Arrays.copyOf(pixels, pixels.length));
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.GUI_CLICK.get(), 1.0F));
    }

    @Override
    protected void init() {
        super.init();
        clearWidgets();
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        gridX = panelX + 14;
        gridY = panelY + 30;

        int rx = gridX + GRID_PX + 14;
        int rw = panelW - GRID_PX - 42; // 162

        // Stencil preset buttons (2 columns x 3 rows)
        DoodleKind[] kinds = DoodleKind.values();
        int bw = (rw - 4) / 2;
        for (int i = 0; i < kinds.length; i++) {
            DoodleKind k = kinds[i];
            int bx = rx + (i % 2) * (bw + 4);
            int by = gridY + 12 + (i / 2) * 20;
            addRenderableWidget(Button.builder(Component.literal(shortName(k)), b -> {
                pushUndo();
                byte[] st = ShapeRecognizer.stencil(k);
                System.arraycopy(st, 0, pixels, 0, pixels.length);
                forcedKind = k;
                recomputeDetection();
                playClick();
                rebuildWidgets();
            }).bounds(bx, by, bw, 18).build());
        }

        // Output mode cycler
        String modeText = "Mode: " + (forcedKind == null ? "Auto" : shortName(forcedKind));
        addRenderableWidget(Button.builder(Component.literal(modeText), b -> {
            if (forcedKind == null) forcedKind = DoodleKind.TUNNEL;
            else if (forcedKind.ordinal() == DoodleKind.values().length - 1) forcedKind = null;
            else forcedKind = DoodleKind.byOrdinal(forcedKind.ordinal() + 1);
            playClick();
            rebuildWidgets();
        }).bounds(rx, gridY + 78, rw, 20).build());

        // Pocket physics selector (for Tunnel/Door portals)
        addRenderableWidget(Button.builder(Component.literal("Zone: " + physicsMode.label), b -> {
            int next = (physicsMode.ordinal() + 1) % PocketPhysicsMode.values().length;
            if (next == 0) next = 1;
            physicsMode = PocketPhysicsMode.byOrdinal(next);
            playClick();
            rebuildWidgets();
        }).bounds(rx, gridY + 102, rw, 20).build());

        // Canvas utility buttons: Mirror, Undo, Clear
        int uw = (rw - 6) / 3;
        addRenderableWidget(Button.builder(Component.literal(mirrorX ? "Mir: ON" : "Mir: Off"), b -> {
            mirrorX = !mirrorX;
            playClick();
            rebuildWidgets();
        }).bounds(rx, gridY + 128, uw, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Undo"), b -> {
            if (!undoStack.isEmpty()) {
                byte[] prev = undoStack.removeFirst();
                System.arraycopy(prev, 0, pixels, 0, pixels.length);
                recomputeDetection();
                playClick();
            }
        }).bounds(rx + uw + 3, gridY + 128, uw, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Clear"), b -> {
            pushUndo();
            Arrays.fill(pixels, (byte) 0);
            recomputeDetection();
            playClick();
        }).bounds(rx + (uw + 3) * 2, gridY + 128, uw, 18).build());

        // Paint & Cancel primary actions
        addRenderableWidget(Button.builder(Component.literal("Paint onto Block"), b -> {
            DoodleKind chosen = forcedKind != null ? forcedKind : detection.kind();
            ClientCartoonState.lastSketchPixels = Arrays.copyOf(pixels, pixels.length);
            ToonNetwork.CHANNEL.sendToServer(new PlaceDoodleC2SPacket(
                    targetPos, targetFace.get3DDataValue(), chosen.ordinal(), physicsMode.ordinal(), pixels));
            playClick();
            onClose();
        }).bounds(rx, gridY + 168, rw - 52, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(rx + rw - 48, gridY + 168, 48, 22).build());
    }

    private static String shortName(DoodleKind k) {
        return switch (k) {
            case CREATURE -> "Buddy";
            case TUNNEL -> "Tunnel";
            case DOOR -> "Door";
            case ANVIL -> "Anvil";
            case SPRING -> "Spring";
            case BOMB -> "Bomb";
        };
    }

    private void paintAt(double mx, double my, int button) {
        int gx = (int) Math.floor((mx - gridX) / CELL);
        int gy = (int) Math.floor((my - gridY) / CELL);
        if (gx < 0 || gx >= ShapeRecognizer.SIZE || gy < 0 || gy >= ShapeRecognizer.SIZE) return;
        if (!strokeRecorded) {
            pushUndo();
            strokeRecorded = true;
        }
        byte col = (button == 1) ? 0 : activeColor;
        pixels[gy * ShapeRecognizer.SIZE + gx] = col;
        if (mirrorX) {
            int mxIdx = ShapeRecognizer.SIZE - 1 - gx;
            pixels[gy * ShapeRecognizer.SIZE + mxIdx] = col;
        }
        recomputeDetection();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // Check palette swatch row below canvas
        int swY = gridY + GRID_PX + 8;
        int swSize = 18;
        int swGap = 3;
        if (my >= swY && my <= swY + swSize) {
            for (int i = 0; i < ShapeRecognizer.PALETTE_ARGB.length; i++) {
                int sx = gridX + i * (swSize + swGap);
                if (mx >= sx && mx <= sx + swSize) {
                    activeColor = (byte) i;
                    playClick();
                    return true;
                }
            }
        }
        strokeRecorded = false;
        if (mx >= gridX && mx < gridX + GRID_PX && my >= gridY && my < gridY + GRID_PX) {
            paintAt(mx, my, button);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (mx >= gridX && mx < gridX + GRID_PX && my >= gridY && my < gridY + GRID_PX) {
            paintAt(mx, my, button);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        strokeRecorded = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF2181A20);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFF3A4150);

        g.drawString(font, "ACME Sketchpad", panelX + 14, panelY + 10, 0xFFF7F1E1, false);
        String det = forcedKind == null ? ("Auto: " + detection.kind().getLabel()) : ("Locked: " + forcedKind.getLabel());
        g.drawString(font, det, panelX + 140, panelY + 10, 0xFFFFBC12, false);

        // Cream paper checkerboard canvas
        g.fill(gridX - 2, gridY - 2, gridX + GRID_PX + 2, gridY + GRID_PX + 2, 0xFF0E0F12);
        for (int y = 0; y < ShapeRecognizer.SIZE; y++) {
            for (int x = 0; x < ShapeRecognizer.SIZE; x++) {
                int x0 = gridX + x * CELL;
                int y0 = gridY + y * CELL;
                int bg = ((x + y) & 1) == 0 ? 0xFFF7F1E1 : 0xFFE6DEC9;
                g.fill(x0, y0, x0 + CELL, y0 + CELL, bg);
                byte c = pixels[y * ShapeRecognizer.SIZE + x];
                if (c != 0) {
                    g.fill(x0, y0, x0 + CELL, y0 + CELL, ShapeRecognizer.argbFor(c));
                }
            }
        }
        if (mirrorX) {
            int mid = gridX + GRID_PX / 2;
            g.fill(mid, gridY, mid + 1, gridY + GRID_PX, 0x991D4ED8);
        }

        // Palette swatches
        int swY = gridY + GRID_PX + 8;
        int swSize = 18;
        int swGap = 3;
        for (int i = 0; i < ShapeRecognizer.PALETTE_ARGB.length; i++) {
            int sx = gridX + i * (swSize + swGap);
            int col = i == 0 ? 0xFFD9CFC0 : ShapeRecognizer.PALETTE_ARGB[i];
            g.fill(sx, swY, sx + swSize, swY + swSize, col);
            if (i == 0) {
                g.drawCenteredString(font, "X", sx + swSize / 2, swY + 5, 0xFFE03131);
            }
            g.renderOutline(sx - 1, swY - 1, swSize + 2, swSize + 2, i == activeColor ? 0xFFFFBC12 : 0xFF475569);
        }

        int rx = gridX + GRID_PX + 14;
        g.drawString(font, "Stencils", rx, gridY + 1, 0xFFCBD5E1, false);
        g.drawString(font, "Left-drag: paint  Right: erase", rx, gridY + 152, 0xFF94A3B8, false);
        g.drawString(font, "Active: " + ShapeRecognizer.PALETTE_NAMES[activeColor], gridX, swY + 21, 0xFFCBD5E1, false);

        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
