package com.spatialmod.client;

import com.spatialmod.ability.Ability;
import com.spatialmod.ability.AbilityService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class SpatialHud {
    private static final String[] KEYS = {"RMB", "R", "Z", "G", "C"};

    private SpatialHud() {
    }

    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        if (ClientState.flash > 0) {
            int a = (int) (ClientState.flash * 150);
            g.fill(0, 0, w, h, (a << 24) | 0xD8CCFF);
        }
        if (!AbilityService.holdsGauntlet(mc.player)) return;

        int slot = 46;
        int gap = 4;
        int total = Ability.values().length * slot + (Ability.values().length - 1) * gap;
        int x = (w - total) / 2;
        int y = h - 78;
        for (Ability ab : Ability.values()) {
            int i = ab.ordinal();
            float cd = ClientState.cooldownFraction(i);
            int x0 = x + i * (slot + gap);
            boolean ready = cd <= 0;
            g.fill(x0, y, x0 + slot, y + 30, 0xB0120A24);
            if (!ready) {
                int fillH = (int) (30 * cd);
                g.fill(x0, y, x0 + slot, y + fillH, 0xB0301850);
            }
            int border = ready ? 0xFFB07CFF : 0xFF4A3A70;
            g.fill(x0, y, x0 + slot, y + 1, border);
            g.fill(x0, y + 29, x0 + slot, y + 30, border);
            g.fill(x0, y, x0 + 1, y + 30, border);
            g.fill(x0 + slot - 1, y, x0 + slot, y + 30, border);
            g.drawCenteredString(mc.font, KEYS[i], x0 + slot / 2, y + 4, ready ? 0xFFFFFF : 0x9090A8);
            g.drawCenteredString(mc.font, Component.translatable("ability.spatialmanipulation." + ab.id), x0 + slot / 2, y + 17,
                    ready ? 0xC9A8FF : 0x6A6080);
        }
    }
}
