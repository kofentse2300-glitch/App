package com.inkwellforge.client.hud;

import com.inkwellforge.core.BossType;
import com.inkwellforge.core.SuperMeterEngine;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class InkwellStageOverlay implements IGuiOverlay {
    public static final InkwellStageOverlay INSTANCE = new InkwellStageOverlay();

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenW, int screenH) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        if (InkwellClientState.inArena) {
            renderProsceniumBorder(g, screenW, screenH);
            renderBossBar(g, mc.font, screenW);
        }

        if (InkwellClientState.inArena || InkwellClientState.autoFire || InkwellClientState.meterCharge > 0) {
            renderPlayerCardsHud(g, mc, screenW, screenH);
        }

        if (InkwellClientState.popupTicks > 0 && !InkwellClientState.popupText.isEmpty()) {
            renderComicPopup(g, mc.font, screenW, screenH);
        }

        if (InkwellClientState.irisProgress < 1.0f) {
            renderIrisWipe(g, screenW, screenH);
        }
    }

    private void renderProsceniumBorder(GuiGraphics g, int w, int h) {
        BossType boss = InkwellClientState.activeBoss;
        RenderSystem.enableBlend();
        int edge = 10;
        int borderColor = 0xCC180F12;
        g.fill(0, 0, w, edge, borderColor);
        g.fill(0, h - edge, w, h, borderColor);
        g.fill(0, 0, edge, h, borderColor);
        g.fill(w - edge, 0, w, h, borderColor);

        int gold = (0xDD << 24) | boss.getTrimColor();
        g.fill(edge, edge, w - edge, edge + 2, gold);
        g.fill(edge, h - edge - 2, w - edge, h - edge, gold);

        // Subtle vintage film dust motes
        int tick = (int) (InkwellClientState.stageTime * 20.0f);
        for (int i = 0; i < 6; i++) {
            int fx = Math.abs((tick * 37 + i * 193) % Math.max(1, w));
            int fy = Math.abs((tick * 23 + i * 107) % Math.max(1, h));
            g.fill(fx, fy, fx + 2, fy + 2, 0x33FFF6DC);
        }
        RenderSystem.disableBlend();
    }

    private void renderBossBar(GuiGraphics g, Font font, int screenW) {
        if (InkwellClientState.bossPhase <= 0 || InkwellClientState.bossHealth <= 0.0f) return;
        BossType boss = InkwellClientState.activeBoss;
        int barW = Math.min(360, screenW - 80);
        int barH = 12;
        int x = (screenW - barW) / 2;
        int y = 20;

        String title = boss.getDisplayName().toUpperCase() + "  •  PHASE " + InkwellClientState.bossPhase;
        int tw = font.width(title);
        g.drawString(font, title, (screenW - tw) / 2 + 1, y - 10, 0xFF1A0F12, false);
        g.drawString(font, title, (screenW - tw) / 2, y - 11, 0xFFFFF2CF, false);

        g.fill(x - 3, y - 3, x + barW + 3, y + barH + 3, 0xEE180D10);
        g.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, (0xFF << 24) | boss.getTrimColor());
        g.fill(x, y, x + barW, y + barH, 0xFF2B1C1E);

        float ratio = Math.max(0.0f, Math.min(1.0f, InkwellClientState.bossHealth / InkwellClientState.bossMaxHealth));
        g.fill(x, y, x + (int) (barW * ratio), y + barH, (0xFF << 24) | boss.getAccentColor());

        int p2x = x + (int) (barW * boss.getPhase2Threshold());
        int p3x = x + (int) (barW * boss.getPhase3Threshold());
        g.fill(p2x - 1, y - 2, p2x + 1, y + barH + 2, 0xFFFFFFFF);
        g.fill(p3x - 1, y - 2, p3x + 1, y + barH + 2, 0xFFFFFFFF);
    }

    private void renderPlayerCardsHud(GuiGraphics g, Minecraft mc, int screenW, int screenH) {
        int baseX = 20;
        int baseY = screenH - 44;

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

        String fireTag = InkwellClientState.autoFire ? " [ON]" : " [OFF]";
        String wText = InkwellClientState.weapon.getDisplayName() + fireTag + "  •  " + InkwellClientState.superArt.getDisplayName();
        g.drawString(mc.font, wText, baseX, baseY - 12, (0xFF << 24) | InkwellClientState.weapon.getColorHex(), true);

        if (InkwellClientState.inArena) {
            String hint = "A/D Move  •  Space×2 Flip+Parry  •  RClick Toggle Fire  •  G Swap  •  C Dash  •  R EX  •  V Super";
            int hw = mc.font.width(hint);
            g.drawString(mc.font, hint, screenW - hw - 20, screenH - 26, 0xDDFFF2CF, true);
        }
    }

    private void renderComicPopup(GuiGraphics g, Font font, int screenW, int screenH) {
        float t = InkwellClientState.popupTicks / (float) Math.max(1, InkwellClientState.popupMaxTicks);
        float scale = 1.6f + (1.0f - t) * 0.55f;
        g.pose().pushPose();
        g.pose().translate(screenW / 2.0f, screenH * 0.30f, 0);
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
