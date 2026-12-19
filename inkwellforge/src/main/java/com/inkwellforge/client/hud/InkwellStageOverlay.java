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
            if (!InkwellClientState.victoryActive && !InkwellClientState.defeatActive) {
                renderBossBar(g, mc.font, screenW);
            }
        }
        if (InkwellClientState.inArena || InkwellClientState.autoFire || InkwellClientState.meterCharge > 0) {
            renderPlayerCardsHud(g, mc, screenW, screenH);
        }
        if (InkwellClientState.flashTicks > 0) {
            renderScreenFlash(g, screenW, screenH);
        }
        if (InkwellClientState.victoryActive) {
            renderVictoryCard(g, mc.font, screenW, screenH);
        } else if (InkwellClientState.defeatActive) {
            renderDefeatCard(g, mc.font, screenW, screenH);
        } else if (InkwellClientState.popupTicks > 0 && !InkwellClientState.popupText.isEmpty()) {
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
        g.fill(0, 0, w, edge, 0xCC180F12);
        g.fill(0, h - edge, w, h, 0xCC180F12);
        g.fill(0, 0, edge, h, 0xCC180F12);
        g.fill(w - edge, 0, w, h, 0xCC180F12);

        int gold = (0xDD << 24) | boss.getTrimColor();
        g.fill(edge, edge, w - edge, edge + 2, gold);
        g.fill(edge, h - edge - 2, w - edge, h - edge, gold);

        int tick = (int) (InkwellClientState.stageTime * 20.0f);
        for (int i = 0; i < 6; i++) {
            int fx = Math.abs((tick * 37 + i * 193) % Math.max(1, w));
            int fy = Math.abs((tick * 23 + i * 107) % Math.max(1, h));
            g.fill(fx, fy, fx + 2, fy + 2, 0x2EFFF6DC);
        }
        RenderSystem.disableBlend();
    }

    private void renderBossBar(GuiGraphics g, Font font, int screenW) {
        if (InkwellClientState.bossPhase <= 0 || InkwellClientState.bossHealth <= 0.0f) return;
        BossType boss = InkwellClientState.activeBoss;
        int barW = Math.min(360, screenW - 90);
        int barH = 12;
        int x = (screenW - barW) / 2;
        int y = 20;

        int secs = InkwellClientState.arenaTimerTicks / 20;
        String title = boss.getDisplayName().toUpperCase()
                + "  •  PHASE " + InkwellClientState.bossPhase
                + "  •  " + String.format("%d:%02d", secs / 60, secs % 60);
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
        int baseY = screenH - 46;

        // Iconic Cuphead HP 3 badge right above cards when in arena!
        if (InkwellClientState.inArena) {
            int hpY = baseY - 26;
            g.fill(baseX - 2, hpY - 2, baseX + 52, hpY + 11, 0xEE180D10);
            int hpCol = InkwellClientState.playerHp <= 1 ? 0xFFFF4F5E : 0xFFFFF2CF;
            g.drawString(mc.font, "HP " + InkwellClientState.playerHp + "/" + InkwellClientState.playerMaxHp,
                    baseX + 3, hpY, hpCol, false);
        }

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
        String aimTag = InkwellClientState.verticalAim > 0 ? " ↑" : (InkwellClientState.verticalAim < 0 ? " ↓" : "");
        String wText = InkwellClientState.weapon.getDisplayName() + fireTag + aimTag + "  •  " + InkwellClientState.superArt.getDisplayName();
        g.drawString(mc.font, wText, baseX, baseY - 12, (0xFF << 24) | InkwellClientState.weapon.getColorHex(), true);

        if (InkwellClientState.inArena) {
            String hint = "A/D Move • W/S Aim • Space×2 Flip/Parry • RClick Fire • G Shot • H Art • C Dash • R EX • V Super • X Exit";
            int hw = mc.font.width(hint);
            g.drawString(mc.font, hint, Math.max(baseX + 100, screenW - hw - 18), screenH - 24, 0xDDFFF2CF, true);
        }
    }

    private void renderVictoryCard(GuiGraphics g, Font font, int screenW, int screenH) {
        int cw = 260;
        int ch = 128;
        int cx = (screenW - cw) / 2;
        int cy = (screenH - ch) / 2 - 12;

        g.fill(cx - 4, cy - 4, cx + cw + 4, cy + ch + 4, 0xEE180D10);
        g.fill(cx - 2, cy - 2, cx + cw + 2, cy + ch + 2, 0xFFFFD452);
        g.fill(cx, cy, cx + cw, cy + ch, 0xF02B1C20);

        String head = "A KNOCKOUT!  —  GRADE: " + InkwellClientState.victoryGrade;
        g.drawString(font, head, cx + (cw - font.width(head)) / 2, cy + 12, 0xFFFFD452, false);

        int secs = InkwellClientState.arenaTimerTicks / 20;
        g.drawString(font, "TIME . . . . . . . . . .  " + String.format("%d:%02d", secs / 60, secs % 60), cx + 22, cy + 38, 0xFFFFF2CF, false);
        g.drawString(font, "HP BONUS . . . . . . .  " + InkwellClientState.playerHp + " / " + InkwellClientState.playerMaxHp, cx + 22, cy + 54, 0xFFFFF2CF, false);
        g.drawString(font, "PARRIES  . . . . . . .  " + InkwellClientState.parryCount, cx + 22, cy + 70, 0xFFFF75D6, false);
        g.drawString(font, "SUPER CARDS  . . . .  " + InkwellClientState.superCardsUsed, cx + 22, cy + 86, 0xFF4AD9FF, false);

        int leftSec = Math.max(1, (InkwellClientState.victoryTicksLeft + 19) / 20);
        String foot = "Returning in " + leftSec + "s  •  Press X to leave now";
        g.drawString(font, foot, cx + (cw - font.width(foot)) / 2, cy + 108, 0xFFFFD452, false);
    }

    private void renderDefeatCard(GuiGraphics g, Font font, int screenW, int screenH) {
        int cw = 260;
        int ch = 92;
        int cx = (screenW - cw) / 2;
        int cy = (screenH - ch) / 2 - 12;

        g.fill(cx - 4, cy - 4, cx + cw + 4, cy + ch + 4, 0xEE180D10);
        g.fill(cx - 2, cy - 2, cx + cw + 2, cy + ch + 2, 0xFFFF4F5E);
        g.fill(cx, cy, cx + cw, cy + ch, 0xF02B1C20);

        String head = "YOU DIED!";
        g.drawString(font, head, cx + (cw - font.width(head)) / 2, cy + 14, 0xFFFF5E6E, false);

        // Classic Cuphead horizontal distance-to-flag bar!
        int bx = cx + 26;
        int bw = cw - 52;
        int by = cy + 44;
        g.fill(bx, by, bx + bw, by + 6, 0xFF5A4046);
        float dmgRatio = Math.max(0.0f, Math.min(1.0f, 1.0f - (InkwellClientState.bossHealth / InkwellClientState.bossMaxHealth)));
        int dotX = bx + (int) (bw * dmgRatio);
        g.fill(bx, by, dotX, by + 6, 0xFFFFD452);
        g.fill(dotX - 3, by - 4, dotX + 3, by + 10, 0xFFFFFFFF); // player marker
        g.fill(bx + bw - 2, by - 8, bx + bw + 2, by + 8, 0xFFFF4F5E); // boss flag

        String foot = "Returning to overworld...  (Press X now)";
        g.drawString(font, foot, cx + (cw - font.width(foot)) / 2, cy + 70, 0xFFFFF2CF, false);
    }

    private void renderScreenFlash(GuiGraphics g, int w, int h) {
        RenderSystem.enableBlend();
        int a = Math.min(90, InkwellClientState.flashTicks * 16);
        g.fill(0, 0, w, h, (a << 24) | InkwellClientState.flashColor);
        RenderSystem.disableBlend();
    }

    private void renderComicPopup(GuiGraphics g, Font font, int screenW, int screenH) {
        float t = InkwellClientState.popupTicks / (float) Math.max(1, InkwellClientState.popupMaxTicks);
        float scale = 1.65f + (1.0f - t) * 0.60f;
        g.pose().pushPose();
        g.pose().translate(screenW / 2.0f, screenH * 0.28f, 0);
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
