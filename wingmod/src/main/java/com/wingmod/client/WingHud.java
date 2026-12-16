package com.wingmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class WingHud {
    private WingHud() {
    }

    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        PlayerFx fx = FxTracker.get(mc.player.getUUID());
        boolean active = fx != null && (fx.gliding || fx.parkour != Pk.NONE);
        if (!active && Pk.stamina >= Pk.MAX_STAMINA - 0.5f) return;
        int bw = 80;
        int x = (w - bw) / 2;
        int y = h - 64;
        g.fill(x - 1, y - 1, x + bw + 1, y + 4, 0xA0000000);
        int fill = (int) (bw * Pk.stamina / Pk.MAX_STAMINA);
        int col = Pk.stamina < 25f ? 0xFFE04040 : 0xFFE8C860;
        g.fill(x, y, x + fill, y + 3, col);
        if (fx != null && fx.gliding) {
            String s = String.format("%.1f m/s", fx.speed() * 20.0);
            g.drawCenteredString(mc.font, s, w / 2, y - 11, 0xFFFFFF);
        }
    }
}
