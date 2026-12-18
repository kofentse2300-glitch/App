package com.shangrilafrontier.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SLFQuestLogScreen extends Screen {
    public SLFQuestLogScreen() {
        super(Component.literal("Chronicle & Quests"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new SLFQuestLogScreen());
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(Component.literal("Replay Opening Cutscene"), b -> {
            onClose();
            SLFCutsceneEngine.startCutscene("opening_firstia");
        }).bounds(this.width / 2 - 110, this.height - 62, 220, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(this.width / 2 - 50, this.height - 34, 100, 22).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        g.fill(28, 22, this.width - 28, this.height - 22, 0xD00B1320);
        g.fill(28, 22, this.width - 28, 24, 0xFFFFC95C);
        g.drawCenteredString(this.font, "\u00a7eUNIQUE SCENARIO EX — BANISHING THE DARK", this.width / 2, 34, 0xFFFFFFFF);
        int x = 52, y = 62;
        g.drawString(this.font, "Chapter I: Arrival in Firstia " + (SLFClientState.storyStage >= 1 ? "\u00a7a[DONE]" : "\u00a7e[ACTIVE]"), x, y, 0xFFFFFFFF, false);
        g.drawString(this.font, "Chapter II: Rampant Forest Hunt (" + SLFClientState.kills + "/3) " + (SLFClientState.storyStage >= 2 ? "\u00a7a[DONE]" : ""), x, y + 20, 0xFFD0E0F0, false);
        g.drawString(this.font, "Colossus I: Lycagon the Nightslayer " + (SLFClientState.lycagonSlain ? "\u00a7a[SLAIN]" : "\u00a77[/slf boss lycagon]"), x, y + 48, 0xFF5CE1FF, false);
        g.drawString(this.font, "Colossus II: Wezaemon the Tombguard " + (SLFClientState.wezaemonSlain ? "\u00a7a[SLAIN]" : "\u00a77[/slf boss wezaemon]"), x, y + 68, 0xFFFFE169, false);
        g.drawString(this.font, "Colossus III: Ctarnidd of the Abyss " + (SLFClientState.ctarniddSlain ? "\u00a7a[SLAIN]" : "\u00a77[/slf boss ctarnidd]"), x, y + 88, 0xFFC080FF, false);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
