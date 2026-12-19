package com.inkwellforge.client.hud;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.core.BossType;
import com.inkwellforge.core.ParallaxMath;
import com.inkwellforge.core.SuperMeterEngine;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class InkwellStageOverlay implements IGuiOverlay {
    public static final InkwellStageOverlay INSTANCE = new InkwellStageOverlay();

    private static final ResourceLocation PARALLAX_FAR =
            new ResourceLocation(InkwellForgeMod.MOD_ID, "textures/parallax/stage_far.png");
    private static final ResourceLocation PARALLAX_MID =
            new ResourceLocation(InkwellForgeMod.MOD_ID, "textures/parallax/stage_mid.png");
    private static final ResourceLocation PARALLAX_CURTAIN =
            new ResourceLocation(InkwellForgeMod.MOD_ID, "textures/parallax/stage_curtain.png");

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenW, int screenH) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        // Only draw full theatrical parallax frame & boss HUD when inside an arena (or popup active)
        if (InkwellClientState.inArena) {
            renderParallaxFrame(g, screenW, screenH);
            renderBossBar(g, mc.font, screenW);
        }

        if (InkwellClientState.inArena || InkwellClientState.meterCharge > 0) {
            renderPlayerCardsHud(g, mc, screenW, screenH);
        }

        if (InkwellClientState.popupTicks > 0 && !InkwellClientState.popupText.isEmpty()) {
            renderComicPopup(g, mc.font, screenW, screenH);
        }

        if (InkwellClientState.irisProgress < 1.0f) {
            renderIrisWipe(g, screenW, screenH);
        }
    }

    private void renderParallaxFrame(GuiGraphics g, int w, int h) {
        BossType boss = InkwellClientState.activeBoss;
        float camX = InkwellClientState.playerX * 14.0f + InkwellClientState.stageTime * 8.0f;

        RenderSystem.enableBlend();
        // Multi-layered parallax skyline strips (top horizon band framing the 2D stage)
        int stripH = Math.max(44, h / 6);
        int tint = boss.getSkyTint();
        g.fillGradient(0, 0, w, stripH, (0xAA << 24) | tint, 0x00000000);

        float farOff = ParallaxMath.computeScrollOffset(camX, 1, 256.0f);
        float midOff = ParallaxMath.computeScrollOffset(camX, 2, 256.0f);
        float nearOff = ParallaxMath.computeScrollOffset(camX, 3, 256.0f);

        RenderSystem.setShaderColor(1f, 1f, 1f, 0.34f);
        tileStrip(g, PARALLAX_FAR, -farOff, 0, w, stripH, 256);
        RenderSystem.setShaderColor(1f, 1f, 1f, 0.42f);
        tileStrip(g, PARALLAX_MID, -midOff, 10, w, stripH, 256);
        RenderSystem.setShaderColor(1f, 1f, 1f, 0.25f);
        tileStrip(g, PARALLAX_CURTAIN, -nearOff, h - 38, w, 38, 256);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        // Subtle 1930s proscenium border + film vignette edge
        int edge = 12;
        int borderColor = 0xCC1C1214;
        g.fill(0, 0, w, edge, borderColor);
        g.fill(0, h - edge, w, h, borderColor);
        g.fill(0, 0, edge, h, borderColor);
        g.fill(w - edge, 0, w, h, borderColor);

        // Warm golden corner trim accents
        int gold = (0xDD << 24) | boss.getTrimColor();
        g.fill(edge, edge, w - edge, edge + 2, gold);
        g.fill(edge, h - edge - 2, w - edge, h - edge, gold);

        // Subtle animated film-grain dust flecks
        int tick = (int) (InkwellClientState.stageTime * 20.0f);
        for (int i = 0; i < 6; i++) {
            int fx = Math.abs((tick * 37 + i * 193) % Math.max(1, w));
            int fy = Math.abs((tick * 23 + i * 107) % Math.max(1, h));
            g.fill(fx, fy, fx + 2, fy + 2, 0x33FFF6DC);
        }
        RenderSystem.disableBlend();
    }

    private void tileStrip(GuiGraphics g, ResourceLocation tex, float offsetX, int y, int w, int h, int tileW) {
        int start = (int) offsetX - tileW;
        for (int x = start; x < w + tileW; x += tileW) {
            g.blit(tex, x, y, tileW, h, 0, 0, 256, 64, 256, 64);
        }
    }

    private void renderBossBar(GuiGraphics g, Font font, int screenW) {
        if (InkwellClientState.bossPhase <= 0 || InkwellClientState.bossHealth <= 0.0f) return;
        BossType boss = InkwellClientState.activeBoss;
        int barW = Math.min(340, screenW - 80);
        int barH = 12;
        int x = (screenW - barW) / 2;
        int y = 20;

        String title = boss.getDisplayName().toUpperCase() + "  •  PHASE " + InkwellClientState.bossPhase;
        int tw = font.width(title);
        g.drawString(font, title, (screenW - tw) / 2 + 1, y - 10, 0xFF1A0F12, false);
        g.drawString(font, title, (screenW - tw) / 2, y - 11, 0xFFFFF2CF, false);

        // Ink border
        g.fill(x - 3, y - 3, x + barW + 3, y + barH + 3, 0xEE180D10);
        g.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, (0xFF << 24) | boss.getTrimColor());
        g.fill(x, y, x + barW, y + barH, 0xFF2B1C1E);

        float ratio = Math.max(0.0f, Math.min(1.0f, InkwellClientState.bossHealth / InkwellClientState.bossMaxHealth));
        int fillW = (int) (barW * ratio);
        g.fill(x, y, x + fillW, y + barH, (0xFF << 24) | boss.getAccentColor());

        // Phase threshold notches (Phase 2 & Phase 3)
        int p2x = x + (int) (barW * boss.getPhase2Threshold());
        int p3x = x + (int) (barW * boss.getPhase3Threshold());
        g.fill(p2x - 1, y - 2, p2x + 1, y + barH + 2, 0xFFFFFFFF);
        g.fill(p3x - 1, y - 2, p3x + 1, y + barH + 2, 0xFFFFFFFF);
    }

    private void renderPlayerCardsHud(GuiGraphics g, Minecraft mc, int screenW, int screenH) {
        int baseX = 22;
        int baseY = screenH - 46;

        // 5-Card Super Meter fan
        int fullCards = InkwellClientState.meterCharge / SuperMeterEngine.CHARGE_PER_CARD;
        float partial = (InkwellClientState.meterCharge % SuperMeterEngine.CHARGE_PER_CARD) / (float) SuperMeterEngine.CHARGE_PER_CARD;
        boolean deckFull = fullCards >= SuperMeterEngine.MAX_CARDS;

        for (int i = 0; i < SuperMeterEngine.MAX_CARDS; i++) {
            int cx = baseX + i * 16;
            int cy = baseY + (deckFull ? (int) (Math.sin(InkwellClientState.stageTime * 8 + i) * 2.0) : 0);
            g.fill(cx - 1, cy - 1, cx + 13, cy + 19, 0xEE180D10);
            if (i < fullCards) {
                g.fill(cx, cy, cx + 12, cy + 18, deckFull ? 0xFFFFD452 : 0xFFFF75D6);
                g.fill(cx + 3, cy + 5, cx + 9, cy + 13, 0xFFFFF8E4);
            } else if (i == fullCards) {
                g.fill(cx, cy, cx + 12, cy + 18, 0xFF33262A);
                int fillH = (int) (18 * partial);
                g.fill(cx, cy + (18 - fillH), cx + 12, cy + 18, 0xFF4AD9FF);
            } else {
                g.fill(cx, cy, cx + 12, cy + 18, 0xAA231A1D);
            }
        }

        // Weapon & Super label
        String wText = InkwellClientState.weapon.getDisplayName() + " [G]  •  "
                + InkwellClientState.superArt.getDisplayName() + (deckFull ? " READY [V]!" : " [V]");
        g.drawString(mc.font, wText, baseX, baseY - 12, (0xFF << 24) | InkwellClientState.weapon.getColorHex(), true);

        // Quick controls hint during arena
        if (InkwellClientState.inArena) {
            String hint = "F: Parry   C: Smoke Dash   R: EX (1 Card)   V: Super (5 Cards)";
            int hw = mc.font.width(hint);
            g.drawString(mc.font, hint, screenW - hw - 22, screenH - 28, 0xDDFFF2CF, true);
        }
    }

    private void renderComicPopup(GuiGraphics g, Font font, int screenW, int screenH) {
        float t = InkwellClientState.popupTicks / (float) Math.max(1, InkwellClientState.popupMaxTicks);
        float scale = 1.6f + (1.0f - t) * 0.6f;
        g.pose().pushPose();
        g.pose().translate(screenW / 2.0f, screenH * 0.34f, 0);
        g.pose().scale(scale, scale, 1.0f);
        String txt = InkwellClientState.popupText;
        int tw = font.width(txt);
        g.drawString(font, txt, -tw / 2 + 1, 1, 0xFF1A0D10, false);
        g.drawString(font, txt, -tw / 2, 0, (0xFF << 24) | InkwellClientState.popupColor, false);
        g.pose().popPose();
    }

    private void renderIrisWipe(GuiGraphics g, int w, int h) {
        float p = InkwellClientState.irisProgress;
        int band = (int) ((1.0f - p) * (h * 0.55f));
        if (band <= 0) return;
        g.fill(0, 0, w, band, 0xFF0E080A);
        g.fill(0, h - band, w, h, 0xFF0E080A);
        int side = (int) ((1.0f - p) * (w * 0.55f));
        g.fill(0, 0, side, h, 0xFF0E080A);
        g.fill(w - side, 0, w, h, 0xFF0E080A);
    }

    private InkwellStageOverlay() {}
}
