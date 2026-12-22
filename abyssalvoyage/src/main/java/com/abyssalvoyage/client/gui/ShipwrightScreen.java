package com.abyssalvoyage.client.gui;

import com.abyssalvoyage.client.ClientWrenchSelection;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.OpenShipwrightScreenPacket;
import com.abyssalvoyage.network.ShipBlueprintActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Wrench screen: shows the auto-detected structure box, lets you move each of its six faces to scale
 * which blocks join the ship, and packs it. Every change asks the server for a fresh estimate.
 */
public class ShipwrightScreen extends Screen {
    private BlockPos anchor, min, max;
    private int blocks;
    private double mass, draft;
    private int verdict;
    private boolean connectedOnly = true, skipTerrain = true;
    private EditBox nameBox;
    private Button connectedBtn, terrainBtn;
    private String lastName = "Sea Wanderer";

    public ShipwrightScreen(OpenShipwrightScreenPacket p) {
        super(Component.literal("Shipwright's Wrench"));
        apply(p);
    }

    private void apply(OpenShipwrightScreenPacket p) {
        this.anchor = p.anchor();
        this.min = p.minPos();
        this.max = p.maxPos();
        this.blocks = p.blockCount();
        this.mass = p.estMass();
        this.verdict = p.verdict();
        this.draft = p.draft();
        ClientWrenchSelection.setBounds(min, max);
    }

    /** Called by the packet handler: updates an open screen in place or opens a new one. */
    public static void open(OpenShipwrightScreenPacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ShipwrightScreen s) {
            s.apply(pkt);
        } else {
            mc.setScreen(new ShipwrightScreen(pkt));
        }
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = Math.max(8, this.height / 2 - 112);
        nameBox = new EditBox(this.font, cx - 100, top + 34, 200, 18, Component.literal("Name"));
        nameBox.setMaxLength(24);
        nameBox.setValue(lastName);
        addRenderableWidget(nameBox);

        int y = top + 66;
        String[][] faces = {{"West", "East"}, {"North", "South"}, {"Down", "Up"}};
        int[][] ids = {{0, 1}, {2, 3}, {4, 5}};
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int id = ids[row][col];
                int bx = cx - 100 + col * 104;
                addRenderableWidget(Button.builder(Component.literal("-"), b -> adjust(id, -1)).bounds(bx, y, 20, 18).build());
                addRenderableWidget(Button.builder(Component.literal(faces[row][col]), b -> {}).bounds(bx + 21, y, 52, 18).build()).active = false;
                addRenderableWidget(Button.builder(Component.literal("+"), b -> adjust(id, 1)).bounds(bx + 74, y, 20, 18).build());
            }
            y += 21;
        }
        connectedBtn = addRenderableWidget(Button.builder(label("Connected only", connectedOnly), b -> {
            connectedOnly = !connectedOnly;
            b.setMessage(label("Connected only", connectedOnly));
            request(0);
        }).bounds(cx - 100, y + 2, 99, 18).build());
        terrainBtn = addRenderableWidget(Button.builder(label("Ignore terrain", skipTerrain), b -> {
            skipTerrain = !skipTerrain;
            b.setMessage(label("Ignore terrain", skipTerrain));
            request(0);
        }).bounds(cx + 1, y + 2, 99, 18).build());
        y += 26;
        addRenderableWidget(Button.builder(Component.literal("Pack Ship"), b -> {
            request(1);
            ClientWrenchSelection.clear();
            onClose();
        }).bounds(cx - 100, y, 99, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> {
            request(2);
            ClientWrenchSelection.clear();
            onClose();
        }).bounds(cx + 1, y, 99, 20).build());
    }

    private static Component label(String s, boolean on) {
        return Component.literal(s + ": " + (on ? "ON" : "OFF"));
    }

    private void adjust(int face, int delta) {
        int minX = min.getX(), minY = min.getY(), minZ = min.getZ();
        int maxX = max.getX(), maxY = max.getY(), maxZ = max.getZ();
        switch (face) {
            case 0 -> minX -= delta;
            case 1 -> maxX += delta;
            case 2 -> minZ -= delta;
            case 3 -> maxZ += delta;
            case 4 -> minY -= delta;
            default -> maxY += delta;
        }
        if (minX > maxX || minY > maxY || minZ > maxZ) return;
        min = new BlockPos(minX, minY, minZ);
        max = new BlockPos(maxX, maxY, maxZ);
        ClientWrenchSelection.setBounds(min, max);
        request(0);
    }

    private void request(int action) {
        lastName = nameBox == null ? lastName : nameBox.getValue();
        ModNetwork.sendToServer(new ShipBlueprintActionPacket(action, anchor, min, max, lastName, connectedOnly, skipTerrain));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int top = Math.max(8, this.height / 2 - 112);
        g.drawCenteredString(this.font, this.title, cx, top, 0x55FFFF);
        int sx = max.getX() - min.getX() + 1, sy = max.getY() - min.getY() + 1, sz = max.getZ() - min.getZ() + 1;
        g.drawCenteredString(this.font, "Box " + sx + " x " + sy + " x " + sz + "   Blocks: " + blocks + "   Mass: " + String.format("%.0f", mass), cx, top + 12, 0xFFFFFF);
        String v;
        int col;
        if (verdict == 0) { v = "Seaworthy - floats (draft " + String.format("%.1f", draft) + ")"; col = 0x55FF55; }
        else if (verdict == 1) { v = "Too heavy - it will sink!"; col = 0xFF5555; }
        else { v = "Nothing to pack yet"; col = 0xFFAA00; }
        g.drawCenteredString(this.font, v, cx, top + 23, col);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
