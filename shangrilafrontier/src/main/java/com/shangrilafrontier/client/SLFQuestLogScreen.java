package com.shangrilafrontier.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SLFQuestLogScreen extends Screen {
    public SLFQuestLogScreen() {
        super(Component.literal("Unique Scenario Chronicle"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new SLFQuestLogScreen());
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        this.addRenderableWidget(Button.builder(Component.literal("Replay Anime Prologue"), b -> {
            onClose();
            SLFCutsceneEngine.startCutscene("opening_anime_prologue");
        }).bounds(cx - 215, this.height - 62, 138, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Lycagon Cutscene"), b -> {
            onClose();
            SLFCutsceneEngine.startCutscene("act3_lycagon_ambush");
        }).bounds(cx - 69, this.height - 62, 138, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Rabituza Cutscene"), b -> {
            onClose();
            SLFCutsceneEngine.startCutscene("act4_rabituza_portal");
        }).bounds(cx + 77, this.height - 62, 138, 22).build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(cx - 50, this.height - 34, 100, 22).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        g.fill(26, 20, this.width - 26, this.height - 20, 0xE2080E1A);
        g.fill(26, 20, this.width - 26, 22, 0xFFFFC95C);
        g.drawCenteredString(this.font, "SHANGRI-LA FRONTIER — UNIQUE SCENARIO CHRONICLE", this.width / 2, 32, 0xFFFFDF80);
        int x = 48, y = 56;
        g.drawString(this.font, "Act I: From Faeria Chronicle to Firstia (Sunraku Build)  " + (SLFClientState.storyStage >= 1 ? "\u00a7a[DONE]" : "\u00a7e[ACTIVE]"), x, y, 0xFFFFFFFF, false);
        g.drawString(this.font, "Act II: Skip Firstia — Rampant Forest Hunt (" + SLFClientState.kills + "/3)  " + (SLFClientState.storyStage >= 2 ? "\u00a7a[DONE]" : "\u00a77[IN PROGRESS]"), x, y + 18, 0xFFD0E0F0, false);
        g.drawString(this.font, "Act III: Lycagon the Nightslayer's Curse  " + (SLFClientState.lycagonSlain ? "\u00a7a[SLAIN]" : (SLFClientState.storyStage >= 2 ? "\u00a7b[TALK TO EMUL — F]" : "\u00a77[LOCKED]")), x, y + 36, 0xFF5CE1FF, false);
        g.drawString(this.font, "Act IV: Invitation from Rabituza & Vysache's Forge  " + (SLFClientState.storyStage >= 2 ? "\u00a7a[UNLOCKED]" : "\u00a77[LOCKED]"), x, y + 54, 0xFFFFB2C8, false);
        g.drawString(this.font, "Act V: Wezaemon the Tombguard  " + (SLFClientState.wezaemonSlain ? "\u00a7a[SLAIN]" : "\u00a77[/slf boss wezaemon]"), x, y + 72, 0xFFFFE169, false);
        g.drawString(this.font, "Act VI: Ctarnidd of the Abyss  " + (SLFClientState.ctarniddSlain ? "\u00a7a[SLAIN]" : "\u00a77[/slf boss ctarnidd]"), x, y + 90, 0xFFC080FF, false);
        g.drawString(this.font, "Tip: Approach Emul or Vysache and press [F] or Right-Click anytime to talk!", x, y + 116, 0xFF9ED5FF, false);
        super.render(g, mx, my, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}
