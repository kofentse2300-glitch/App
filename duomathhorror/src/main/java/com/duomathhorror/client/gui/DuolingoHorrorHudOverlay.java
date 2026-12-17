package com.duomathhorror.client.gui;

import com.duomathhorror.DuoMathHorrorMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class DuolingoHorrorHudOverlay {
    private static final ResourceLocation JUMPSCARE_TEX =
            new ResourceLocation(DuoMathHorrorMod.MODID, "textures/gui/jumpscare_owl.png");

    private static int correctStreak = 0;
    private static int wrongStreak = 0;
    private static int anger = 0;
    private static int hideTicks = 0;
    private static int huntTicks = 0;
    private static int jumpscareTicks = 0;

    public static void updateState(int c, int w, int a, int hide, int hunt) {
        correctStreak = c;
        wrongStreak = w;
        anger = a;
        hideTicks = hide;
        huntTicks = hunt;
    }

    public static void triggerJumpscare(int ticks) {
        jumpscareTicks = ticks;
    }

    public static final IGuiOverlay HUD_OVERLAY = (gui, gfx, partialTick, w, h) -> {
        if (jumpscareTicks > 0) {
            jumpscareTicks--;
            int jitterX = (int) ((Math.random() - 0.5) * 24);
            int jitterY = (int) ((Math.random() - 0.5) * 24);
            gfx.fill(0, 0, w, h, 0xCC160202);
            gfx.blit(JUMPSCARE_TEX, w / 2 - 96 + jitterX, h / 2 - 96 + jitterY, 0, 0, 192, 192, 192, 192);
            gfx.drawCenteredString(gui.getFont(), "§4§lSTREAK TERMINATED", w / 2 + jitterX, h / 2 + 108, 0xFFEF4444);
            return;
        }

        if (hideTicks > 0) {
            int secs = (int) Math.ceil(hideTicks / 20.0);
            int boxW = 280;
            int x = (w - boxW) / 2;
            gfx.fill(x, 18, x + boxW, 74, 0xDD1A0808);
            gfx.fill(x, 18, x + boxW, 21, 0xFF58CC02);
            gfx.drawCenteredString(gui.getFont(), "§a§lDUOLINGO WARNING", w / 2, 26, 0xFF58CC02);
            gfx.drawCenteredString(gui.getFont(), "§cYOU HAVE " + secs + " SECONDS TO HIDE!", w / 2, 42, 0xFFFFFFFF);
            gfx.drawCenteredString(gui.getFont(), "§710 wrong answers in a row...", w / 2, 56, 0xFFA1A1AA);
        } else if (huntTicks > 0) {
            int secs = (int) Math.ceil(huntTicks / 20.0);
            gfx.fill(0, 0, w, 6, 0xAA1F4D12);
            gfx.fill(0, h - 6, w, h, 0xAA1F4D12);
            gfx.drawCenteredString(gui.getFont(), "§4§lSURVIVE THE OWL: " + secs + "s", w / 2, 16, 0xFFEF4444);
        } else if (correctStreak > 0 || wrongStreak > 0) {
            gfx.drawString(gui.getFont(), "§aStreak: " + correctStreak + "/5  §cWrong: " + wrongStreak + "/10", 10, 10, 0xFFFFFF);
        }
    };
}
