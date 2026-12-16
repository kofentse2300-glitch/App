package com.apexsupercars.client;

import com.apexsupercars.ModConfig;
import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.network.CheatActionPacket;
import com.apexsupercars.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SupercarCheatScreen extends Screen {
    public SupercarCheatScreen() {
        super(Component.literal("Apex Supercars — Car Cheats"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 96;
        int bw = 180;
        int bh = 20;

        SupercarEntity car = getTargetCar();
        boolean noDamage = car != null && car.isGodMode();
        boolean noFuel = car != null && car.isInfiniteFuel();
        boolean noWind = !ModConfig.CLIENT.windEffectEnabled.get();

        // Row 1: Exact 4 Requested Car Cheats
        addRenderableWidget(Button.builder(
                Component.literal("No Damage: " + (noDamage ? "ON" : "OFF")),
                b -> {
                    send(CheatActionPacket.ACTION_TOGGLE_GODMODE, 0);
                    boolean next = !b.getMessage().getString().endsWith("ON");
                    b.setMessage(Component.literal("No Damage: " + (next ? "ON" : "OFF")));
                }).bounds(cx - bw - 4, y, bw, bh).build());

        addRenderableWidget(Button.builder(
                Component.literal("Repair Car (75/75 Hearts)"),
                b -> send(CheatActionPacket.ACTION_REPAIR, 0)).bounds(cx + 4, y, bw, bh).build());

        y += 24;
        addRenderableWidget(Button.builder(
                Component.literal("No Wind Streak: " + (noWind ? "ON" : "OFF")),
                b -> {
                    boolean nextWindEnabled = !ModConfig.CLIENT.windEffectEnabled.get();
                    ModConfig.CLIENT.windEffectEnabled.set(nextWindEnabled);
                    b.setMessage(Component.literal("No Wind Streak: " + (!nextWindEnabled ? "ON" : "OFF")));
                }).bounds(cx - bw - 4, y, bw, bh).build());

        addRenderableWidget(Button.builder(
                Component.literal("No Fuel Consumption: " + (noFuel ? "ON" : "OFF")),
                b -> {
                    send(CheatActionPacket.ACTION_TOGGLE_INF_FUEL, 0);
                    boolean next = !b.getMessage().getString().endsWith("ON");
                    b.setMessage(Component.literal("No Fuel Consumption: " + (next ? "ON" : "OFF")));
                }).bounds(cx + 4, y, bw, bh).build());

        y += 28;
        // Row 2: Refuel & Overdrive & Spawn
        addRenderableWidget(Button.builder(Component.literal("Refill Tank (100%)"),
                b -> send(CheatActionPacket.ACTION_REFUEL_FULL, 0)).bounds(cx - bw - 4, y, bw, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Toggle 4+ Block Wall Climb"),
                b -> send(CheatActionPacket.ACTION_TOGGLE_WALLCLIMB, 0)).bounds(cx + 4, y, bw, bh).build());

        y += 24;
        addRenderableWidget(Button.builder(Component.literal("Spawn Crimson Hypercar"),
                b -> send(CheatActionPacket.ACTION_SPAWN_CRIMSON, 0)).bounds(cx - bw - 4, y, bw, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Spawn Obsidian Carbon"),
                b -> send(CheatActionPacket.ACTION_SPAWN_CRIMSON, 1)).bounds(cx + 4, y, bw, bh).build());

        y += 24;
        addRenderableWidget(Button.builder(Component.literal("Give Car + Fuel + Repair Kit"),
                b -> send(CheatActionPacket.ACTION_GIVE_KIT, 0)).bounds(cx - bw, y, bw * 2, bh).build());

        y += 26;
        addRenderableWidget(Button.builder(Component.literal("Speed 1.0x"),
                b -> send(CheatActionPacket.ACTION_SET_SPEED_MULT, 1.0f)).bounds(cx - 184, y, 88, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Speed 1.5x"),
                b -> send(CheatActionPacket.ACTION_SET_SPEED_MULT, 1.5f)).bounds(cx - 90, y, 88, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Speed 2.2x"),
                b -> send(CheatActionPacket.ACTION_SET_SPEED_MULT, 2.2f)).bounds(cx + 4, y, 88, bh).build());
        addRenderableWidget(Button.builder(Component.literal("Speed 3.0x"),
                b -> send(CheatActionPacket.ACTION_SET_SPEED_MULT, 3.0f)).bounds(cx + 98, y, 88, bh).build());

        y += 28;
        addRenderableWidget(Button.builder(Component.literal("Done"),
                b -> this.onClose()).bounds(cx - 50, y, 100, bh).build());
    }

    private SupercarEntity getTargetCar() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        if (mc.player.getVehicle() instanceof SupercarEntity sc) return sc;
        return mc.level.getEntitiesOfClass(SupercarEntity.class, mc.player.getBoundingBox().inflate(16.0))
                .stream().findFirst().orElse(null);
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
