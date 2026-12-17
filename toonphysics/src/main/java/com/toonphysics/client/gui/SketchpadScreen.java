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
 * Fast, friendly 16x16 ACME Sketchpad:
 *  - 1-click stamp row (Tunnel, Door, Anvil, Spring, Bomb, Buddy) with optional Instant Place toggle
 *  - Freehand pixel canvas with 1px/2px brush, mirror mode, undo, clear, and auto-detect
 *  - Remembers last stamp so Shift+Right-Click with the Ink Brush drops it instantly without opening the GUI!
 */
public class SketchpadScreen extends Screen {
    private static final int CELL = 12;
    private static final int GRID_PX = ShapeRecognizer.SIZE * CELL; // 192x192

    private final BlockPos targetPos;
    private final Direction targetFace;
    private final byte[] pixels = new byte[ShapeRecognizer.PIXEL_COUNT];
    private final Deque<byte[]> undoStack = new ArrayDeque<>();

    private byte activeColor = 1;
    private int brushSize = 1;
    private boolean mirrorX = false;
    private boolean instantPlace = false;
    private DoodleKind forcedKind = ClientCartoonState.lastSketchKind;
    private PocketPhysicsMode physicsMode = ClientCartoonState.lastSketchPhysics;
    private ShapeRecognizer.Detection detection = new ShapeRecognizer.Detection(DoodleKind.CREATURE, "Freehand");

    private int panelX, panelY, panelW = 408, panelH = 268;
    private int gridX, gridY;
    private boolean strokeRecorded = false;

    public SketchpadScreen(BlockPos pos, Direction face) {
        super(Component.translatable("screen.toonphysics.sketchpad"));
        this.targetPos = pos;
        this.targetFace = face;
        if (ClientCartoonState.lastSketchPixels != null && ClientCartoonState.lastSketchPixels.length == ShapeRecognizer.PIXEL_COUNT) {
            System.arraycopy(ClientCartoonState.lastSketchPixels, 0, pixels, 0, pixels.length);
        } else {
            DoodleKind def = forcedKind != null ? forcedKind : DoodleKind.SPRING;
            System.arraycopy(ShapeRecognizer.stencil(def), 0, pixels, 0, pixels.length);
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

    private void submit(DoodleKind chosen) {
        ClientCartoonState.lastSketchPixels = Arrays.copyOf(pixels, pixels.length);
        ClientCartoonState.lastSketchKind = chosen;
        ClientCartoonState.lastSketchPhysics = physicsMode;
        ToonNetwork.CHANNEL.sendToServer(new PlaceDoodleC2SPacket(
                targetPos, targetFace.get3DDataValue(), chosen.ordinal(), physicsMode.ordinal(), pixels));
        playClick();
        onClose();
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
        int rw = panelW - GRID_PX - 42; // 174

        // Big 1-click stamp buttons (2 columns x 3 rows)
        DoodleKind[] kinds = {DoodleKind.TUNNEL, DoodleKind.DOOR, DoodleKind.ANVIL, DoodleKind.SPRING, DoodleKind.BOMB, DoodleKind.CREATURE};
        int bw = (rw - 4) / 2;
        for (int i = 0; i < kinds.length; i++) {
            DoodleKind k = kinds[i];
            int bx = rx + (i % 2) * (bw + 4);
            int by = gridY + 12 + (i / 2) * 21;
            String lbl = (forcedKind == k) ? ("[" + shortName(k) + "]") : shortName(k);
            addRenderableWidget(Button.builder(Component.literal(lbl), b -> {
                pushUndo();
                byte[] st = ShapeRecognizer.stencil(k);
                System.arraycopy(st, 0, pixels, 0, pixels.length);
                forcedKind = k;
                recomputeDetection();
                if (instantPlace) {
                    submit(k);
                } else {
                    playClick();
                    rebuildWidgets();
                }
            }).bounds(bx, by, bw, 19).build());
        }

        // Mode & Instant Stamp row
        String modeText = "Type: " + (forcedKind == null ? "Auto" : shortName(forcedKind));
        addRenderableWidget(Button.builder(Component.literal(modeText), b -> {
            if (forcedKind == null) forcedKind = DoodleKind.TUNNEL;
            else if (forcedKind.ordinal() == DoodleKind.values().length - 1) forcedKind = null;
            else forcedKind = DoodleKind.byOrdinal(forcedKind.ordinal() + 1);
            playClick();
            rebuildWidgets();
        }).bounds(rx, gridY + 80, bw, 18).build());

        addRenderableWidget(Button.builder(Component.literal(instantPlace ? "1-Click: ON" : "1-Click: Off"), b -> {
            instantPlace = !instantPlace;
            playClick();
            rebuildWidgets();
        }).bounds(rx + bw + 4, gridY + 80, bw, 18).build());

        // Pocket room physics selector (used when placing Tunnel/Door)
        DoodleKind eff = forcedKind != null ? forcedKind : detection.kind();
        String zoneLbl = eff.isPortal() ? ("Room: " + physicsMode.label) : "Room: (Tunnel/Door)";
        addRenderableWidget(Button.builder(Component.literal(zoneLbl), b -> {
            int next = (physicsMode.ordinal() + 1) % PocketPhysicsMode.values().length;
            if (next == 0) next = 1;
            physicsMode = PocketPhysicsMode.byOrdinal(next);
            playClick();
            rebuildWidgets();
        }).bounds(rx, gridY + 102, rw, 18).build());

        // Drawing tools: Size, Mirror, Undo, Clear
        int uw = (rw - 9) / 4;
        addRenderableWidget(Button.builder(Component.literal(brushSize + "px"), b -> {
            brushSize = (brushSize == 1) ? 2 : 1;
            playClick();
            rebuildWidgets();
        }).bounds(rx, gridY + 125, uw, 18).build());
        addRenderableWidget(Button.builder(Component.literal(mirrorX ? "Mir*" : "Mir"), b -> {
            mirrorX = !mirrorX;
            playClick();
            rebuildWidgets();
        }).bounds(rx + (uw + 3), gridY + 125, uw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Undo"), b -> {
            if (!undoStack.isEmpty()) {
                byte[] prev = undoStack.removeFirst();
                System.arraycopy(prev, 0, pixels, 0, pixels.length);
                recomputeDetection();
                playClick();
            }
        }).bounds(rx + (uw + 3) * 2, gridY + 125, uw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Clear"), b -> {
            pushUndo();
            Arrays.fill(pixels, (byte) 0);
            forcedKind = null;
            recomputeDetection();
            playClick();
            rebuildWidgets();
        }).bounds(rx + (uw + 3) * 3, gridY + 125, uw, 18).build());

        // Primary Bring to Life! button + Close
        addRenderableWidget(Button.builder(Component.literal("Bring to Life!"), b -> {
            submit(forcedKind != null ? forcedKind : detection.kind());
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
        for (int dy = 0; dy < brushSize; dy++) {
            for (int dx = 0; dx < brushSize; dx++) {
                int px = gx + dx, py = gy + dy;
                if (px >= 0 && px < 16 && py >= 0 && py < 16) {
                    pixels[py * 16 + px] = col;
                    if (mirrorX) pixels[py * 16 + (15 - px)] = col;
                }
            }
        }
        recomputeDetection();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int swY = gridY + GRID_PX + 8;
        int swSize = 18, swGap = 3;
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
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF5141218);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFF38BDF8);

        g.drawString(font, "ACME Sketchpad — Stamp or Draw", panelX + 14, panelY + 11, 0xFFFFF8E8, false);
        int rx = gridX + GRID_PX + 14;
        g.drawString(font, "Quick Stamps", rx, gridY + 1, 0xFFFFC11E, false);

        DoodleKind eff = forcedKind != null ? forcedKind : detection.kind();
        g.drawString(font, "Will spawn: " + eff.getLabel(), rx, gridY + 149, 0xFF38BDF8, false);
        g.drawString(font, "Tip: Shift+Right-Click stamps fast!", gridX, panelY + panelH - 15, 0xFF94A3B8, false);

        // Warm drafting-paper 16x16 canvas
        g.fill(gridX - 1, gridY - 1, gridX + GRID_PX + 1, gridY + GRID_PX + 1, 0xFF141218);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int cx = gridX + x * CELL, cy = gridY + y * CELL;
                int bg = ((x + y) % 2 == 0) ? 0xFFF6F5F1 : 0xFFE9E6DC;
                g.fill(cx, cy, cx + CELL, cy + CELL, bg);
                byte c = pixels[y * 16 + x];
                if (c != 0) g.fill(cx, cy, cx + CELL, cy + CELL, ShapeRecognizer.argbFor(c));
            }
        }
        if (mirrorX) {
            g.fill(gridX + GRID_PX / 2, gridY, gridX + GRID_PX / 2 + 1, gridY + GRID_PX, 0x881D4ED8);
        }

        // Palette swatches
        int swY = gridY + GRID_PX + 8;
        for (int i = 0; i < ShapeRecognizer.PALETTE_ARGB.length; i++) {
            int sx = gridX + i * 21;
            int col = i == 0 ? 0xFFF6F5F1 : ShapeRecognizer.PALETTE_ARGB[i];
            g.fill(sx, swY, sx + 18, swY + 18, col);
            if (i == 0) {
                g.fill(sx + 3, swY + 8, sx + 15, swY + 10, 0xFFE52B2B);
            }
            g.renderOutline(sx - 1, swY - 1, 20, 20, activeColor == i ? 0xFFFFC11E : 0xFF475569);
        }

        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
