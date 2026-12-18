package com.shangrilafrontier.client;

import com.shangrilafrontier.core.SLFRegion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class SLFHudOverlay {
    public static void render(GuiGraphics g, int w, int h) {
        // Render screen-space anime speed lines and impact flash FIRST
        SLFAnimeVfxEngine.renderScreenOverlay(g, w, h);

        if (SLFCutsceneEngine.active) {
            SLFCutsceneEngine.renderOverlay(g, w, h);
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        // Top-left RPG Level & Region card
        int x = 10, y = 10;
        g.fill(x, y, x + 188, y + 48, 0xB80A111D);
        g.fill(x, y, x + 188, y + 2, 0xFF4BE4FF);
        SLFRegion reg = SLFRegion.at(mc.player.getX(), mc.player.getZ());
        g.drawString(mc.font, "\u00a7bLv." + SLFClientState.level + " \u00a7f" + reg.displayName, x + 8, y + 7, 0xFFFFFFFF, true);

        // Fusion gauge bar
        g.fill(x + 8, y + 21, x + 178, y + 28, 0xFF1D2A3F);
        int fusW = (int) (170 * Math.min(1f, SLFClientState.fusionGauge / 100f));
        g.fill(x + 8, y + 21, x + 8 + fusW, y + 28, SLFClientState.fusionGauge >= 100f ? 0xFFFFD84A : 0xFF5CE1FF);
        g.drawString(mc.font, "SP: " + SLFClientState.skillPoints + "   Fusion: " + (int) SLFClientState.fusionGauge + "%", x + 8, y + 33, 0xFFB8C9DC, false);

        // Combo counter
        if (SLFClientState.combo >= 2) {
            String comboTxt = SLFClientState.combo + " HIT!";
            int cx = w - 88;
            g.fill(cx - 8, 12, w - 10, 36, 0xB8181020);
            g.fill(cx - 8, 12, w - 10, 14, 0xFFFFD84A);
            g.drawString(mc.font, comboTxt, cx, 19, 0xFFFFE680, true);
        }

        // Lock-on target indicator
        if (SLFClientState.lockTarget != null && SLFClientState.lockTarget.isAlive()) {
            String name = SLFClientState.lockTarget.getName().getString();
            int hp = (int) Math.ceil(SLFClientState.lockTarget.getHealth());
            int max = (int) Math.ceil(SLFClientState.lockTarget.getMaxHealth());
            int bw = 180;
            int bx = (w - bw) / 2;
            g.fill(bx, 10, bx + bw, 32, 0xB8120E18);
            g.drawCenteredString(mc.font, name + " (" + hp + "/" + max + ")", w / 2, 14, 0xFFFFE8D0);
            int hw = (int) ((bw - 12) * Math.max(0f, Math.min(1f, hp / (float) Math.max(1, max))));
            g.fill(bx + 6, 25, bx + 6 + hw, 29, 0xFFFF5E78);
        }

        // Crisp interactive NPC prompt banner when near Emul or Vysache
        if (!SLFClientState.nearbyNpcPrompt.isEmpty() && mc.screen == null) {
            int pw = mc.font.width(SLFClientState.nearbyNpcPrompt) + 24;
            int px = (w - pw) / 2;
            int py = h - 92;
            g.fill(px, py, px + pw, py + 20, 0xD80A1220);
            g.fill(px, py, px + pw, py + 2, 0xFFFFCF5E);
            g.drawCenteredString(mc.font, SLFClientState.nearbyNpcPrompt, w / 2, py + 6, 0xFFFFFFFF);
        }

        // Compact bottom keybind hint bar
        String hint = "RMB:Skill  R:Dash  G:TwinMoon  Z:Parry  C:Tempest  F:Talk  X:Lock  K:Skills  J:Story  M:OST";
        int hw = mc.font.width(hint) + 16;
        g.fill((w - hw) / 2, h - 70, (w + hw) / 2, h - 56, 0x90070D16);
        g.drawCenteredString(mc.font, hint, w / 2, h - 67, 0xFFD0E4F5);
    }

    private SLFHudOverlay() {}
}
