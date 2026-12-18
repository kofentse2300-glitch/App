package com.shangrilafrontier.client;

import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class SLFCutsceneEngine {
    public static boolean active = false;
    public static String currentId = "";
    public static int ticks = 0;
    public static int duration = 140;
    public static String speaker = "";
    public static String line = "";
    public static String dialogueId = "";

    public static void startCutscene(String id) {
        active = true;
        currentId = id;
        ticks = 0;
        switch (id) {
            case "opening_firstia" -> {
                duration = 160;
                speaker = "Emul (Vorpal Bunny)";
                line = "Welcome to Shangri-La Frontier! The Seven Colossi stir across Firstia... Ready your Vorpal Choppers!";
                dialogueId = "emul_intro";
                SLFMusicEngine.setTheme(0);
            }
            case "boss_lycagon" -> {
                duration = 130;
                speaker = "COLOSSUS AWAKENS";
                line = "Lycagon the Nightslayer emerges from the shadows. Brace for the Shadow Mark!";
                SLFMusicEngine.setTheme(3);
            }
            case "boss_wezaemon" -> {
                duration = 130;
                speaker = "COLOSSUS AWAKENS";
                line = "Wezaemon the Tombguard draws his odachi beneath Setsuna's sky. Prepare for Clear Sky!";
                SLFMusicEngine.setTheme(4);
            }
            case "boss_ctarnidd" -> {
                duration = 130;
                speaker = "COLOSSUS AWAKENS";
                line = "Ctarnidd of the Abyss warps the horizon! Watch for inversion orbs!";
                SLFMusicEngine.setTheme(5);
            }
            default -> {
                duration = 110;
                speaker = "Chronicle";
                line = "A Unique Scenario unfolds before you...";
            }
        }
    }

    public static void openDialogue(String id) {
        active = true;
        currentId = "dialogue";
        dialogueId = id;
        ticks = 0;
        duration = 320;
        switch (id) {
            case "emul_intro" -> {
                speaker = "Emul";
                line = "Hiya! Defeat 3 monsters near Rampant Forest and I'll lead you to Father Vysache in Rabituza! [Space to accept]";
            }
            case "emul_rabituza" -> {
                speaker = "Emul";
                line = "You have a true Vorpal Soul! Visit Vysache beside the crimson Torii gate to forge Togetsu!";
            }
            default -> {
                speaker = "Emul";
                line = "Use /slf boss lycagon, wezaemon, or ctarnidd when you're ready to challenge the Seven Colossi!";
            }
        }
    }

    public static void tick() {
        if (!active) return;
        ticks++;
        if (ticks >= duration) {
            finish();
        }
    }

    public static void advance() {
        if (!active) return;
        if (!dialogueId.isEmpty()) {
            SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.DialogueChoiceC2S(dialogueId, 0));
        }
        finish();
    }

    public static void finish() {
        active = false;
        dialogueId = "";
        ticks = 0;
    }

    public static float getProgress() {
        return Mth.clamp((float) ticks / Math.max(1, duration), 0f, 1f);
    }

    public static void renderOverlay(GuiGraphics g, int w, int h) {
        if (!active) return;
        float p = getProgress();
        float barEase = Math.min(1f, ticks / 14f);
        int barH = (int) (h * 0.11f * barEase);
        // Cinema letterbox bars
        g.fill(0, 0, w, barH, 0xE806090F);
        g.fill(0, h - barH - 64, w, h, 0xE806090F);
        g.fill(0, h - barH - 65, w, h - barH - 63, 0xFF4BE4FF);

        Minecraft mc = Minecraft.getInstance();
        int boxX = Math.max(24, w / 2 - 240);
        int boxY = h - barH - 54;
        g.drawString(mc.font, "\u00a7b" + speaker, boxX, boxY, 0xFFFFFFFF, true);
        int chars = Math.min(line.length(), ticks * 2 + 6);
        String shown = line.substring(0, chars);
        g.drawWordWrap(mc.font, net.minecraft.network.chat.Component.literal(shown), boxX, boxY + 14, Math.min(480, w - 48), 0xFFF2F6FA);
        if (p > 0.15f) {
            g.drawString(mc.font, "\u00a77[SPACE / ENTER] Continue", boxX, boxY + 46, 0xFF9FB4C8, false);
        }
    }

    private SLFCutsceneEngine() {}
}
