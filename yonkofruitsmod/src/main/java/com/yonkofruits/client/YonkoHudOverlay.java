package com.yonkofruits.client;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.core.AbilityDefinition;
import com.yonkofruits.core.FormDefinition;
import com.yonkofruits.core.FruitCatalog;
import com.yonkofruits.core.FruitType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

public final class YonkoHudOverlay {
    public static final IGuiOverlay HUD = (gui, gfx, partialTick, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        mc.player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
            var state = cap.state();
            if (state.getFruit() == FruitType.NONE) return;

            Font font = mc.font;
            FruitType fruit = state.getFruit();
            FormDefinition form = state.getActiveForm();
            int accent = fruit.getAccentColor() | 0xFF000000;
            int primary = fruit.getPrimaryColor() | 0xFF000000;

            // Left compact fruit + form + Haki/Energy panel
            int x = 10;
            int y = height - 68;
            int w = 164;
            gfx.fill(x, y, x + w, y + 58, 0xA811131A);
            gfx.fill(x, y, x + 3, y + 58, accent);

            gfx.drawString(font, fruit.getShortName(), x + 8, y + 6, primary, false);
            gfx.drawString(font, form.displayName(), x + 8, y + 18, 0xFFE2E8F0, false);

            // Haki / Stamina bar
            float pct = Math.max(0f, Math.min(1f, state.getEnergy() / FruitCatalog.MAX_ENERGY));
            gfx.fill(x + 8, y + 32, x + w - 8, y + 40, 0xFF1E293B);
            gfx.fill(x + 8, y + 32, x + 8 + (int) ((w - 16) * pct), y + 40, accent);

            String status = "R: Form" + (form.canFly() ? (state.isFlightActive() ? "  |  H: Fly ON" : "  |  H: Fly OFF") : "");
            gfx.drawString(font, status, x + 8, y + 44, 0xFF94A3B8, false);

            // Right compact ability slots
            List<AbilityDefinition> abilities = FruitCatalog.getAbilities(fruit);
            int slotW = 48;
            int totalW = abilities.size() * (slotW + 4);
            int startX = width - totalW - 10;
            int sy = height - 42;
            for (int i = 0; i < abilities.size(); i++) {
                AbilityDefinition ab = abilities.get(i);
                int sx = startX + i * (slotW + 4);
                int cd = state.getCooldown(ab.slot());
                boolean ready = cd <= 0 && state.getEnergy() >= ab.energyCost();
                gfx.fill(sx, sy, sx + slotW, sy + 32, ready ? 0xB8111827 : 0x9926161C);
                gfx.fill(sx, sy, sx + slotW, sy + 2, ready ? accent : 0xFF475569);

                gfx.drawString(font, "[" + ab.keyLabel() + "]", sx + 4, sy + 5, ready ? primary : 0xFF64748B, false);
                String label = cd > 0 ? String.format("%.1fs", cd / 20.0) : shortLabel(ab.displayName());
                gfx.drawString(font, label, sx + 4, sy + 18, ready ? 0xFFF8FAFC : 0xFF94A3B8, false);
            }

            // Cinematic One Piece attack / transformation callout banner
            String banner = YonkoClientEvents.getBannerText();
            if (!banner.isEmpty() && YonkoClientEvents.getBannerTicks() > 0) {
                int alpha = Math.min(255, YonkoClientEvents.getBannerTicks() * 14);
                int color = (alpha << 24) | (YonkoClientEvents.getBannerColor() & 0xFFFFFF);
                int bw = font.width(banner) * 2;
                gfx.pose().pushPose();
                gfx.pose().translate(width / 2.0f, 36.0f, 0.0f);
                gfx.pose().scale(1.65f, 1.65f, 1.0f);
                int tw = font.width(banner);
                gfx.drawString(font, banner, -tw / 2, 0, color, true);
                gfx.pose().popPose();
                if (bw < 0) gfx.fill(0, 0, 0, 0, 0);
            }
        });
    };

    private static String shortLabel(String name) {
        String clean = name.split(" ")[0];
        return clean.length() > 7 ? clean.substring(0, 7) : clean;
    }

    private YonkoHudOverlay() {}
}
