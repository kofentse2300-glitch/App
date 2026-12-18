package com.godshand.client;

import com.godshand.item.GodsHandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/**
 * Minimal diegetic off-hand keybind chips showing [R] Asteroid Pull and [G] Crimson Ascension
 * with smooth vertical cooldown fills.
 */
public final class GodsHandHud {
    private GodsHandHud() {}

    public static void render(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || !GodsHandItem.isInOffHand(player) || ClientState.isCutsceneActive()) {
            return;
        }

        int baseX = 18;
        int baseY = height - 48;
        drawChip(g, mc, baseX, baseY, "R", "METEOR", ClientState.getAsteroidCooldownRatio(), 0xFFD98B2B);
        drawChip(g, mc, baseX + 74, baseY, "G", "CRIMSON", ClientState.getBloodCooldownRatio(), 0xFFC91E32);
    }

    private static void drawChip(GuiGraphics g, Minecraft mc, int x, int y,
                                 String key, String label, float cdRatio, int accentArgb) {
        int w = 64;
        int h = 30;
        // Obsidian glass backdrop
        g.fill(x, y, x + w, y + h, 0xCC0D0E13);
        // Subtle top accent line
        g.fill(x, y, x + w, y + 2, cdRatio > 0.0f ? 0x66444650 : accentArgb);
        // Vertical cooldown veil
        if (cdRatio > 0.0f) {
            int fillH = (int) (h * cdRatio);
            g.fill(x, y + (h - fillH), x + w, y + h, 0x66000000);
        }
        // Key letter & compact label
        int keyColor = cdRatio > 0.0f ? 0xFF7D808D : accentArgb;
        g.drawString(mc.font, key, x + 7, y + 11, keyColor, false);
        g.drawString(mc.font, label, x + 19, y + 11, cdRatio > 0.0f ? 0xFF6B6E78 : 0xFFEAECEF, false);
    }
}
