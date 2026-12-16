package com.apexsupercars.client;

import com.apexsupercars.ModConfig;
import com.apexsupercars.entity.SupercarEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class SupercarHudOverlay {
    private SupercarHudOverlay() {}

    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (!(mc.player.getVehicle() instanceof SupercarEntity car)) return;

        float speed = Math.abs(car.getSpeed());
        int kmh = Math.round(speed * 20.0f * 3.6f);
        boolean windOn = ModConfig.CLIENT.windEffectEnabled.get();

        // 1. Toggleable Corner Wind Streaks (R key / No Wind Streak cheat)
        if (windOn && speed > 0.35f) {
            float intensity = Mth.clamp((speed - 0.35f) / 2.2f, 0.0f, 1.0f);
            drawCornerWind(g, w, h, intensity, mc.player.tickCount);
        }

        // 2. Compact Supercar Telemetry Bar
        int panelW = 264;
        int panelH = 44;
        int px = (w - panelW) / 2;
        int py = h - 84;
        g.fill(px, py, px + panelW, py + panelH, 0xC40E1015);
        g.fill(px, py, px + panelW, py + 2, car.getVariant().accentColor);

        String gearStr = car.getSpeed() < -0.05f ? "R" : String.valueOf(car.getGear());
        String spdText = String.format("%d KM/H  G%s", kmh, gearStr);
        g.drawString(mc.font, spdText, px + 8, py + 5, 0xFFFFFFFF, false);

        String status = car.isWrecked() ? "WRECKED!"
                : (car.isClimbingWall() ? "WALL CLIMB"
                : (car.isNitroActive() ? "NITRO [C]"
                : (car.isBraking() ? "AIRBRAKE"
                : (windOn ? "Wind: ON [R]" : "No Wind [R]"))));
        int statusCol = car.isWrecked() ? 0xFFFF4545
                : (car.isClimbingWall() || car.isNitroActive() ? 0xFF38BDF8 : 0xFFA1A1AA);
        int sw = mc.font.width(status);
        g.drawString(mc.font, status, px + panelW - sw - 8, py + 5, statusCol, false);

        // Armor Hearts Bar (75 Hearts)
        float hp = car.getCarHealth();
        float maxHp = car.getCarMaxHealth();
        int barW = 114;
        int hx = px + 8;
        int hy = py + 22;
        g.fill(hx, hy, hx + barW, hy + 5, 0xFF27272A);
        int hpFill = car.isGodMode() ? barW : Math.round(barW * Mth.clamp(hp / maxHp, 0f, 1f));
        int hpCol = car.isGodMode() ? 0xFF38BDF8 : (hp < 40f ? 0xFFEF4444 : 0xFF22C55E);
        g.fill(hx, hy, hx + hpFill, hy + 5, hpCol);
        String hpLbl = car.isGodMode() ? "NO DMG" : String.format("%.0f/%.0f ♥", hp / 2f, maxHp / 2f);
        g.drawString(mc.font, hpLbl, hx, hy - 8, 0xFFD4D4D8, false);

        // Fuel Bar
        float fuel = car.getFuel();
        int fx = px + 142;
        g.fill(fx, hy, fx + barW, hy + 5, 0xFF27272A);
        int fuelFill = car.isInfiniteFuel() ? barW : Math.round(barW * Mth.clamp(fuel / SupercarEntity.MAX_FUEL, 0f, 1f));
        int fuelCol = car.isInfiniteFuel() ? 0xFF38BDF8 : (fuel < 20f ? 0xFFF97316 : 0xFFFACC15);
        g.fill(fx, hy, fx + fuelFill, hy + 5, fuelCol);
        String fuelLbl = car.isInfiniteFuel() ? "NO FUEL USED" : String.format("FUEL: %.0f%%", fuel);
        g.drawString(mc.font, fuelLbl, fx, hy - 8, 0xFFD4D4D8, false);

        String keysHint = "Space Gas · Shift Rev · R-Click Climb · C Nitro · J Exit · K Cheats";
        int kw = mc.font.width(keysHint);
        g.drawString(mc.font, keysHint, px + (panelW - kw) / 2, py + 32, 0xFF9CA3AF, false);
    }

    private static void drawCornerWind(GuiGraphics g, int w, int h, float intensity, int ticks) {
        int alpha = (int) (intensity * 165);
        int colBright = (alpha << 24) | 0xE2F1FF;
        int colSoft = ((alpha / 2) << 24) | 0x94C5F8;
        int[][] corners = {{0, 0, 1, 1}, {w, 0, -1, 1}, {0, h, 1, -1}, {w, h, -1, -1}};
        for (int c = 0; c < 4; c++) {
            int cx = corners[c][0];
            int cy = corners[c][1];
            int sx = corners[c][2];
            int sy = corners[c][3];
            for (int i = 0; i < 6; i++) {
                float phase = ((ticks * 0.35f + i * 0.27f + c * 0.19f) % 1.0f);
                int len = (int) (18 + 38 * intensity * (0.5f + 0.5f * ((i % 3) / 2.0f)));
                int offset = (int) (phase * 70.0f);
                int angleSpread = 10 + i * 16;
                int x0 = cx + sx * (offset + angleSpread);
                int y0 = cy + sy * (offset + (5 - i) * 12);
                int steps = 5;
                for (int s = 0; s < steps; s++) {
                    int px = x0 + sx * (s * len / steps);
                    int py = y0 + sy * (s * len / (steps * 2));
                    if (px >= 0 && px < w && py >= 0 && py < h) {
                        int col = (s % 2 == 0) ? colBright : colSoft;
                        g.fill(px, py, px + 3, py + 2, col);
                    }
                }
            }
        }
    }
}
