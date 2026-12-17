package com.portalgun.client;

import com.portalgun.core.PortalColor;
import com.portalgun.core.PortalData;
import com.portalgun.core.PortalManager;
import com.portalgun.item.PortalGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Minimal, iconic split-arc dual-portal crosshair shown only while holding the Portal Gun. */
public final class PortalCrosshairOverlay implements IGuiOverlay {
    public static final PortalCrosshairOverlay INSTANCE = new PortalCrosshairOverlay();

    private PortalCrosshairOverlay() {}

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || mc.screen != null) return;
        if (!PortalGunItem.isHolding(player)) return;

        boolean hasBlue = false;
        boolean hasOrange = false;
        for (PortalData p : PortalManager.getPortals(player.level())) {
            if (p.getOwnerId().equals(player.getUUID())) {
                if (p.getColor() == PortalColor.BLUE) hasBlue = true;
                else hasOrange = true;
            }
        }

        int cx = screenWidth / 2;
        int cy = screenHeight / 2;

        // Top-left arc: Blue portal (105..255 degrees)
        drawArc(g, cx, cy, 9.0, 12.0, 108, 248, hasBlue ? 0xEE18A8FF : 0x6618A8FF, hasBlue);
        // Bottom-right arc: Orange portal (-72..68 degrees)
        drawArc(g, cx, cy, 9.0, 12.0, -72, 68, hasOrange ? 0xEEFF7A14 : 0x66FF7A14, hasOrange);

        // Crisp center indicator pixel matching last fired portal color
        int state = PortalGunItem.getColorState(PortalGunItem.getHeldStack(player));
        int dot = switch (state) {
            case 1 -> 0xFF5CE1FF;
            case 2 -> 0xFFFFAE42;
            default -> 0xFFE6FAFF;
        };
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, dot);
    }

    private static void drawArc(GuiGraphics g, int cx, int cy, double rx, double ry,
                                int startDeg, int endDeg, int argb, boolean active) {
        int thickness = active ? 2 : 1;
        for (int deg = startDeg; deg <= endDeg; deg += 4) {
            double rad = Math.toRadians(deg);
            int x = cx + (int) Math.round(Math.cos(rad) * rx);
            int y = cy + (int) Math.round(Math.sin(rad) * ry);
            g.fill(x, y, x + thickness, y + thickness, argb);
        }
    }
}
