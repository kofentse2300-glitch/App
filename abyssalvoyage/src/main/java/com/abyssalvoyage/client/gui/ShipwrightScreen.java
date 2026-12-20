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

public class ShipwrightScreen extends Screen {
    private BlockPos minPos;
    private BlockPos maxPos;
    private final BlockPos center;
    private EditBox nameBox;

    public ShipwrightScreen(OpenShipwrightScreenPacket pkt) {
        super(Component.literal("Shipwright Builder"));
        this.minPos = pkt.minPos();
        this.maxPos = pkt.maxPos();
        this.center = new BlockPos(
                (minPos.getX() + maxPos.getX()) / 2,
                minPos.getY(),
                (minPos.getZ() + maxPos.getZ()) / 2
        );
    }

    public static void open(OpenShipwrightScreenPacket pkt) {
        ClientWrenchSelection.setBounds(pkt.minPos(), pkt.maxPos());
        Minecraft.getInstance().setScreen(new ShipwrightScreen(pkt));
    }

    private void applyPreset(int halfW, int height, int halfL) {
        minPos = new BlockPos(center.getX() - halfW, center.getY(), center.getZ() - halfL);
        maxPos = new BlockPos(center.getX() + halfW, center.getY() + height - 1, center.getZ() + halfL);
        ClientWrenchSelection.setBounds(minPos, maxPos);
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        nameBox = new EditBox(this.font, cx - 102, cy - 78, 204, 20, Component.literal("Ship Name"));
        nameBox.setValue("Sea Wanderer");
        nameBox.setMaxLength(28);
        this.addRenderableWidget(nameBox);

        // One-click size presets (super intuitive on PC AND Zalith touch!)
        this.addRenderableWidget(Button.builder(Component.literal("Raft 3×3"), b -> applyPreset(1, 3, 1)).bounds(cx - 102, cy - 52, 65, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Skiff 5×7"), b -> applyPreset(2, 4, 3)).bounds(cx - 33, cy - 52, 66, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Ship 7×11"), b -> applyPreset(3, 6, 5)).bounds(cx + 37, cy - 52, 65, 20).build());

        // Simple centered scale +/- buttons
        addSymmetricRow(cx, cy - 24, "Width", 1, 0, 0);
        addSymmetricRow(cx, cy + 0, "Height", 0, 1, 0);
        addSymmetricRow(cx, cy + 24, "Length", 0, 0, 1);

        // Big primary confirm button
        this.addRenderableWidget(Button.builder(Component.literal("§a✔ Pack Ship Into Inventory"), btn -> {
            ModNetwork.sendToServer(new ShipBlueprintActionPacket(minPos, maxPos, nameBox.getValue(), true));
            ClientWrenchSelection.clear();
            this.onClose();
        }).bounds(cx - 102, cy + 54, 204, 24).build());

        this.addRenderableWidget(Button.builder(Component.literal("Keep Outline & Close"), btn -> {
            ModNetwork.sendToServer(new ShipBlueprintActionPacket(minPos, maxPos, nameBox.getValue(), false));
            ClientWrenchSelection.setBounds(minPos, maxPos);
            this.onClose();
        }).bounds(cx - 72, cy + 84, 144, 20).build());
    }

    private void addSymmetricRow(int cx, int y, String label, int ax, int ay, int az) {
        this.addRenderableWidget(Button.builder(Component.literal("− " + label), b -> {
            BlockPos nMin = minPos.offset(ax, 0, az);
            BlockPos nMax = maxPos.offset(-ax, -ay, -az);
            if (nMax.getX() >= nMin.getX() && nMax.getY() >= nMin.getY() && nMax.getZ() >= nMin.getZ()) {
                minPos = nMin;
                maxPos = nMax;
                ClientWrenchSelection.setBounds(minPos, maxPos);
            }
        }).bounds(cx - 102, y, 98, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("+ " + label), b -> {
            minPos = minPos.offset(-ax, 0, -az);
            maxPos = maxPos.offset(ax, ay, az);
            ClientWrenchSelection.setBounds(minPos, maxPos);
        }).bounds(cx + 4, y, 98, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int cy = this.height / 2;
        g.fill(cx - 116, cy - 112, cx + 116, cy + 112, 0xE0071626);
        g.drawCenteredString(this.font, "§bShipwright Builder", cx, cy - 102, 0xFFFFFF);
        int sx = maxPos.getX() - minPos.getX() + 1;
        int sy = maxPos.getY() - minPos.getY() + 1;
        int sz = maxPos.getZ() - minPos.getZ() + 1;
        g.drawCenteredString(this.font, "§7Box: §f" + sx + "W × " + sy + "H × " + sz + "L §8(Auto-Helm added)", cx, cy - 90, 0xCCCCCC);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
