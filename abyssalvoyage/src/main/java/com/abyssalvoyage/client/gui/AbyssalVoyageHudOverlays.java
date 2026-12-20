package com.abyssalvoyage.client.gui;

import com.abyssalvoyage.client.ClientFishingState;
import com.abyssalvoyage.client.ClientWeatherState;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.item.TranqSniperItem;
import com.abyssalvoyage.network.FishingStatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class AbyssalVoyageHudOverlays {
    public static final IGuiOverlay OCEAN_HUD = (gui, g, partialTick, w, h) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        OceanWeatherEngine.WeatherState ws = ClientWeatherState.get();
        double time = mc.level.getGameTime() + partialTick;

        // Top-right subtle breeze & sea state compass
        String compass = ws.phase.displayName + " • Wind " + OceanWeatherEngine.compassCardinal(ws.windAngleRad)
                + " " + (int) Math.round(ws.windStrength * 14) + " kt";
        int cw = mc.font.width(compass) + 14;
        g.fill(w - cw - 8, 8, w - 8, 24, 0x99081421);
        g.drawString(mc.font, "§b" + compass, w - cw - 1, 12, 0xFFFFFF);

        // Tsunami warning banner
        if (ws.isTsunamiLive(time)) {
            g.fill(w / 2 - 125, 10, w / 2 + 125, 30, 0xCC7F1D1D);
            g.drawCenteredString(mc.font, "§f§l⚠ TSUNAMI ACTIVE — HOLD THE HELM!", w / 2, 16, 0xFEF08A);
        }

        // Ship Helm Dashboard when piloting a custom ship
        if (mc.player.getVehicle() instanceof CustomShipEntity ship) {
            int bw = 186;
            int bx = w / 2 - bw / 2;
            int by = h - 76;
            g.fill(bx, by, bx + bw, by + 28, 0xAA081421);
            float hpRatio = Math.max(0f, Math.min(1f, ship.getHullHp() / Math.max(1f, ship.getMaxHullHp())));
            g.drawString(mc.font, "§b" + ship.getShipName() + (ship.isCapsized() ? " §c[CAPSIZED]" : ""), bx + 6, by + 4, 0xFFFFFF);
            g.fill(bx + 6, by + 16, bx + bw - 6, by + 22, 0xFF1E293B);
            g.fill(bx + 6, by + 16, bx + 6 + (int) ((bw - 12) * hpRatio), by + 22, hpRatio > 0.35f ? 0xFF22D3EE : 0xFFEF4444);
        }

        // Active R-Spam Fishing Minigame Gauge
        FishingStatePacket fs = ClientFishingState.get();
        if (fs.active()) {
            int pw = 200;
            int px = w / 2 - pw / 2;
            int py = h / 2 + 38;
            g.fill(px - 6, py - 18, px + pw + 6, py + 34, 0xD00B1726);
            g.drawCenteredString(mc.font, "§f§lSPAM [R] / USE! §r" + fs.fishName(), w / 2, py - 12, fs.color());
            // Catch progress bar
            g.fill(px, py, px + pw, py + 10, 0xFF1E293B);
            g.fill(px, py, px + (int) (pw * fs.progress()), py + 10, 0xFF34D399);
            // Line tension bar
            g.drawString(mc.font, "§7Tension", px, py + 14, 0xCCCCCC);
            g.fill(px + 48, py + 16, px + pw, py + 23, 0xFF1E293B);
            int tColor = fs.tension() > 0.8f ? 0xFFEF4444 : 0xFF38BDF8;
            g.fill(px + 48, py + 16, px + 48 + (int) ((pw - 48) * fs.tension()), py + 23, tColor);
        }

        // Tranquilizer Sniper scope overlay
        if (mc.player.isUsingItem() && mc.player.getUseItem().getItem() instanceof TranqSniperItem) {
            renderScope(g, w, h);
        }
    };

    private static void renderScope(GuiGraphics g, int w, int h) {
        int cx = w / 2;
        int cy = h / 2;
        g.fill(0, 0, w, cy - 95, 0xAA020617);
        g.fill(0, cy + 95, w, h, 0xAA020617);
        g.fill(0, cy - 95, cx - 95, cy + 95, 0xAA020617);
        g.fill(cx + 95, cy - 95, w, cy + 95, 0xAA020617);
        g.fill(cx - 95, cy, cx + 95, cy + 1, 0xCC38BDF8);
        g.fill(cx, cy - 95, cx + 1, cy + 95, 0xCC38BDF8);
    }

    private AbyssalVoyageHudOverlays() {}
}
