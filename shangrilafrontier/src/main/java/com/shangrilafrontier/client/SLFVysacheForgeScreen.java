package com.shangrilafrontier.client;

import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SLFVysacheForgeScreen extends Screen {
    private static final String[][] RECIPES = {
        {"togetsu", "Togetsu Twin Blades (3 Vorpal Shards)"},
        {"aradval", "Aradval Greatblade (4 Vorpal Shards)"},
        {"kogetsu", "Kogetsu Katana (2 Vorpal Shards)"},
        {"lycagon_fang", "Nightslayer Fang Blade (1 Fang Shard)"},
        {"wezaemon_odachi", "Clear Sky Odachi (1 Clear Sky Core)"},
        {"ctarnidd_staff", "Ctarnidd Abyss Staff (1 Abyssal Pearl)"},
        {"holy_water", "Eristella Holy Water (1 Vorpal Shard)"}
    };

    public SLFVysacheForgeScreen() {
        super(Component.literal("Vysache's Master Forge"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new SLFVysacheForgeScreen());
    }

    @Override
    protected void init() {
        int bw = Math.min(280, this.width - 60);
        int x = (this.width - bw) / 2;
        for (int i = 0; i < RECIPES.length; i++) {
            String id = RECIPES[i][0];
            String label = RECIPES[i][1];
            this.addRenderableWidget(Button.builder(Component.literal("Forge: " + label),
                b -> SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.ForgeCraftC2S(id)))
                .bounds(x, 64 + i * 26, bw, 22).build());
        }
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(this.width / 2 - 50, this.height - 34, 100, 22).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        g.fill(24, 18, this.width - 24, this.height - 18, 0xD2140E0C);
        g.fill(24, 18, this.width - 24, 20, 0xFFFF9B52);
        g.drawCenteredString(this.font, "\u00a76RABITUZA — VYSACHE'S MASTER FORGE", this.width / 2, 32, 0xFFFFFFFF);
        g.drawCenteredString(this.font, "Craft Colossi & Vorpal weapons from your hunt", this.width / 2, 46, 0xFFD9C6B2);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
