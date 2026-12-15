package com.tidalwave.surfmod.client;

import com.tidalwave.surfmod.entity.AbstractSurfboardEntity;
import com.tidalwave.surfmod.entity.AbstractSurfboardEntity.SurfAnimState;
import com.tidalwave.surfmod.entity.BizarreSurfboardEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class SurfHudOverlay {

    private static SurfAnimState currentState = SurfAnimState.IDLE;
    private static boolean inBarrel = false;
    private static int trickScore = 0;
    private static float speedMps = 0.0f;

    public static void updateTelemetry(SurfAnimState state, boolean barrel, int score, float speed) {
        currentState = state;
        inBarrel = barrel;
        trickScore = score;
        speedMps = speed;
    }

    public static final IGuiOverlay OVERLAY = (gui, guiGraphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof AbstractSurfboardEntity board)) return;

        int x = 14;
        int y = screenHeight - 62;
        int boxW = 196;
        int boxH = 48;

        guiGraphics.fill(x, y, x + boxW, y + boxH, 0xAA0B1220);

        String modeLabel = board instanceof BizarreSurfboardEntity ? "BIZARRE WAVE" : "OCEAN SURF";
        String statusText = inBarrel ? "IN THE BARREL" : currentState.name().replace('_', ' ');
        int accent = board instanceof BizarreSurfboardEntity ? 0xFF38BDF8 : (inBarrel ? 0xFF22D3EE : 0xFFF59E0B);

        guiGraphics.drawString(mc.font, modeLabel + " · " + statusText, x + 8, y + 7, accent, false);
        guiGraphics.drawString(mc.font,
                String.format("Speed: %.1f m/s   Score: %d", speedMps, trickScore),
                x + 8, y + 22, 0xFFE2E8F0, false);
        guiGraphics.drawString(mc.font, "[R] Trick  [C] Tuck  [Space] Pump  [Shift] Bail", x + 8, y + 34, 0xFF94A3B8, false);
    };

    private SurfHudOverlay() {}
}
