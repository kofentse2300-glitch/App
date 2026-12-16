package com.apexsupercars.client;

import com.apexsupercars.ModConfig;
import com.apexsupercars.network.CheatActionPacket;
import com.apexsupercars.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SupercarCheatScreen extends Screen {
    public SupercarCheatScreen() {
        super(Component.literal("Apex Supercars — Cheats & Visuals"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 96;
        int bw = 180;
        int bh = 20;

        addRenderableWidget(Button.builder(
                Component.literal("Corner Wind FX: " + (ModConfig.CLIENT.windEffectEnabled.get() ? "ON" : "OFF")),
                b -> {
                    boolean next = !ModConfig.CLIENT.windEffectEnabled.get();
                    ModConfig.CLIENT.windEffectEnabled.set(next);
                    b.setMessage(Component.literal("Corner Wind FX: " + (next ? "ON" : "OFF")));
                }).bounds(cx - bw / 2, y, bw, bh).build());

        y += 26;
        addRenderableWidget(Button.builder(Component.literal("Spawn Crimson Hypercar"),
                b -> send(CheatActionPacket.ACTION_SPAWN_CRIMSON, 0)).bounds(cx - bw - 4, y, bw, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Spawn Obsidian Carbon"),
                b -> send(CheatActionPacket.ACTION_SPAWN_CRIMSON, 1)).bounds(cx + 4, y, bw, bh).build());

        y += 24;
        addRenderableWidget(Button.builder(Component.literal("Repair Car (75 Hearts)"),
                b -> send(CheatActionPacket.ACTION_REPAIR, 0)).bounds(cx - bw - 4, y, bw, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Refuel Tank (100%)"),
                b -> send(CheatActionPacket.ACTION_REFUEL_FULL, 0)).bounds(cx + 4, y, bw, bh).build());

        y += 24;
        addRenderableWidget(Button.builder(Component.literal("Toggle Infinite Fuel"),
                b -> send(CheatActionPacket.ACTION_TOGGLE_INF_FUEL, 0)).bounds(cx - bw - 4, y, bw, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Toggle Godmode Armor"),
                b -> send(CheatActionPacket.ACTION_TOGGLE_GODMODE, 0)).bounds(cx + 4, y, bw, bh).build());

        y += 24;
        addRenderableWidget(Button.builder(Component.literal("Toggle Wall Climb (4+ Blk)"),
                b -> send(CheatActionPacket.ACTION_TOGGLE_WALLCLIMB, 0)).bounds(cx - bw - 4, y, bw, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Give Car + Maintenance Kit"),
                b -> send(CheatActionPacket.ACTION_GIVE_KIT, 0)).bounds(cx + 4, y, bw, bh).build());

        y += 26;
        addRenderableWidget(Button.builder(Component.literal("Speed 1.0x"),
                b -> send(CheatActionPacket.ACTION_SET_SPEED_MULT, 1.0f)).bounds(cx - 184, y, 88, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Speed 1.5x"),
                b -> send(CheatActionPacket.ACTION_SET_SPEED_MULT, 1.5f)).bounds(cx - 90, y, 88, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Speed 2.2x"),
                b -> send(CheatActionPacket.ACTION_SET_SPEED_MULT, 2.2f)).bounds(cx + 4, y, 88, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Speed 3.0x"),
                b -> send(CheatActionPacket.ACTION_SET_SPEED_MULT, 3.0f)).bounds(cx + 98, y, 88, bh).build());

        y += 30;
        addRenderableWidget(Button.builder(Component.literal("Done"),
                b -> this.onClose()).bounds(cx - 50, y, 100, bh).build());
    }

    private void send(int action, float param) {
        ModNetwork.CHANNEL.sendToServer(new CheatActionPacket(action, param));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 120, 0xFFFFFFFF);
        super.render(g, mouseX, mouseY, pt);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
