package com.deepwake.client.gui;

import com.deepwake.client.ClientWrenchSelection;
import com.deepwake.network.ModNetwork;
import com.deepwake.network.OpenShipwrightScreenPacket;
import com.deepwake.network.ShipBlueprintActionPacket;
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
    private EditBox nameBox;

    public ShipwrightScreen(OpenShipwrightScreenPacket pkt) {
        super(Component.literal("Shipwright Blueprint"));
        this.minPos = pkt.minPos();
        this.maxPos = pkt.maxPos();
    }

    public static void open(OpenShipwrightScreenPacket pkt) {
        ClientWrenchSelection.setBounds(pkt.minPos(), pkt.maxPos());
        Minecraft.getInstance().setScreen(new ShipwrightScreen(pkt));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        nameBox = new EditBox(this.font, cx - 95, cy - 68, 190, 20, Component.literal("Vessel Name"));
        nameBox.setValue("Sea Wanderer");
        nameBox.setMaxLength(28);
        this.addRenderableWidget(nameBox);

        // X/Y/Z Scale expansion & shrink buttons
        addScaleRow(cx, cy - 32, "Width (X)", 1, 0, 0);
        addScaleRow(cx, cy - 6, "Height (Y)", 0, 1, 0);
        addScaleRow(cx, cy + 20, "Length (Z)", 0, 0, 1);

        this.addRenderableWidget(Button.builder(Component.literal("Confirm & Pack Ship"), btn -> {
            ModNetwork.sendToServer(new ShipBlueprintActionPacket(minPos, maxPos, nameBox.getValue(), true));
            ClientWrenchSelection.clear();
            this.onClose();
        }).bounds(cx - 95, cy + 54, 190, 22).build());

        this.addRenderableWidget(Button.builder(Component.literal("Close (Keep Box)"), btn -> {
            ModNetwork.sendToServer(new ShipBlueprintActionPacket(minPos, maxPos, nameBox.getValue(), false));
            ClientWrenchSelection.setBounds(minPos, maxPos);
            this.onClose();
        }).bounds(cx - 60, cy + 82, 120, 20).build());
    }

    private void addScaleRow(int cx, int y, String label, int ax, int ay, int az) {
        this.addRenderableWidget(Button.builder(Component.literal("- " + label), b -> {
            BlockPos nextMax = maxPos.offset(-ax, -ay, -az);
            if (nextMax.getX() >= minPos.getX() && nextMax.getY() >= minPos.getY() && nextMax.getZ() >= minPos.getZ()) {
                maxPos = nextMax;
                ClientWrenchSelection.setBounds(minPos, maxPos);
            }
        }).bounds(cx - 102, y, 96, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("+ " + label), b -> {
            maxPos = maxPos.offset(ax, ay, az);
            ClientWrenchSelection.setBounds(minPos, maxPos);
        }).bounds(cx + 6, y, 96, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int cy = this.height / 2;
        g.fill(cx - 118, cy - 102, cx + 118, cy + 110, 0xD00B1726);
        g.drawCenteredString(this.font, "§bShipwright Blueprint Scaler", cx, cy - 92, 0xFFFFFF);
        int sx = maxPos.getX() - minPos.getX() + 1;
        int sy = maxPos.getY() - minPos.getY() + 1;
        int sz = maxPos.getZ() - minPos.getZ() + 1;
        g.drawCenteredString(this.font, "§7Size: §f" + sx + " × " + sy + " × " + sz + " §7(" + (sx * sy * sz) + " vol)", cx, cy - 80, 0xCCCCCC);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
