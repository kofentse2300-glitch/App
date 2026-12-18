package com.shangrilafrontier.client;

import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Multi-shot cinematic cutscene engine faithful to the Shangri-La Frontier anime.
 * Choreographs camera cuts (establishing wide, hero close-up, boss low-angle, orbiting title card),
 * renders stylized anime character portraits, typewriter captions, and letterbox framing.
 */
public final class SLFCutsceneEngine {

    public record Shot(String speaker, String subtitle, String titleCard,
                       int durationTicks, float camDist, float camHeight,
                       float yawStart, float yawEnd, float roll, int portraitKind,
                       int accentColor, boolean speedLines) {}

    public static boolean active = false;
    public static String currentId = "";
    private static Shot[] shots = new Shot[0];
    private static int shotIndex = 0;
    private static int shotTicks = 0;
    private static String onFinishDialogue = "";

    public static void startCutscene(String id) {
        currentId = id;
        shotIndex = 0;
        shotTicks = 0;
        onFinishDialogue = "";
        switch (id) {
            case "opening_anime_prologue", "opening_firstia" -> {
                SLFMusicEngine.setTheme(0);
                onFinishDialogue = "emul_intro";
                shots = new Shot[] {
                    new Shot("RAKURO HIZUTOME (SUNRAKU)",
                        "After conquering the glitchy trash-game 'Faeria Chronicle Online', Rakuro steps into a god-tier VRMMO: Shangri-La Frontier.",
                        "", 135, 9.5f, 3.8f, 120f, 155f, 0f, 1, 0xFF5CE1FF, false),
                    new Shot("CHARACTER BUILD — PEAK TRASH-GAME HUNTER",
                        "Maxed Agility & Luck, skipped armor, bought a shoebill bird mask for style, and spent every penny on twin Vorpal Choppers.",
                        "", 140, 3.1f, 0.45f, 175f, 215f, -1.8f, 1, 0xFFFFCF5E, false),
                    new Shot("SKIPPING THE TUTORIAL TOWN",
                        "\"No time to linger in Firstia! Let's sprint straight through Rampant Forest to Thirdrema and find a real fight!\"",
                        "", 130, 6.2f, 1.8f, 260f, 320f, 2.2f, 1, 0xFF7EFFB2, true),
                    new Shot("SHANGRI-LA FRONTIER",
                        "Beyond the clay terraces, the Seven Colossi awaken. Unique Scenario EX awaits those brave enough to defy death.",
                        "SHANGRI-LA FRONTIER", 120, 7.6f, 2.9f, 40f, 110f, 0f, 0, 0xFF5CE1FF, true),
                    new Shot("EMUL — GUIDE OF RABITUZA",
                        "A Vorpal Bunny in a top hat waves right beside Firstia's archway! Walk up and press [F] or Right-Click to talk to Emul.",
                        "", 140, 4.2f, 1.0f, 195f, 225f, 0f, 2, 0xFFFF7AA2, false),
                };
            }
            case "act3_lycagon_ambush", "boss_lycagon" -> {
                SLFMusicEngine.setTheme(3);
                onFinishDialogue = "emul_after_lycagon";
                shots = new Shot[] {
                    new Shot("NIGHTFALL ON THE TRAIL",
                        "A suffocating silence falls over the forest. The sky darkens as cyan shadow flames pierce the mist...",
                        "", 115, 7.5f, 2.2f, 160f, 200f, 2.8f, 4, 0xFF56EEFF, true),
                    new Shot("COLOSSUS OF THE NIGHT",
                        "Lycagon the Nightslayer descends! Its piercing gaze locks onto Sunraku — marking him with the dreaded Shadow Curse!",
                        "LYCAGON THE NIGHTSLAYER", 130, 5.4f, 0.35f, 15f, 80f, -3.2f, 4, 0xFF42F0FF, true),
                    new Shot("UNIQUE SCENARIO EX UNLOCKED",
                        "You survived Lycagon's Curse! Return to Emul ([F / RMB]) to receive the Invitation from Rabituza!",
                        "", 125, 4.6f, 1.3f, 210f, 260f, 0f, 2, 0xFFFFCF5E, false),
                };
            }
            case "act4_rabituza_portal" -> {
                SLFMusicEngine.setTheme(2);
                shots = new Shot[] {
                    new Shot("EMUL — INVITATION FROM RABITUZA",
                        "\"You caught the eye of the Nightslayer himself! Step beneath the crimson Torii gate — Father Vysache wants to meet you!\"",
                        "UNIQUE SCENARIO: RABITUZA", 135, 5.8f, 1.6f, 130f, 205f, 0f, 2, 0xFFFF8CA8, false),
                    new Shot("VYSACHE — BOSS OF RABITUZA",
                        "\"Hmph... Not bad for a naked bird-head. Bring me Vorpal Shards and I'll forge blades worthy of challenging the Seven Colossi!\"",
                        "", 130, 4.0f, 1.1f, 320f, 360f, -1.5f, 3, 0xFFFFD468, false),
                };
            }
            case "boss_wezaemon" -> {
                SLFMusicEngine.setTheme(4);
                shots = new Shot[] {
                    new Shot("GRAVEYARD OF HEROES",
                        "Under Setsuna's drifting clouds, ancient gears grind awake atop the stone memorial.",
                        "", 110, 8.2f, 2.5f, 60f, 120f, 0f, 5, 0xFF88D8FF, false),
                    new Shot("COLOSSUS — CLEAR SKY",
                        "Wezaemon the Tombguard draws his glowing odachi. Survive ten minutes of Clear Sky or break his steel!",
                        "WEZAEMON THE TOMBGUARD", 130, 4.8f, 0.5f, 170f, 235f, -2.5f, 5, 0xFFFFE169, true),
                };
            }
            case "boss_ctarnidd" -> {
                SLFMusicEngine.setTheme(5);
                shots = new Shot[] {
                    new Shot("ABYSSAL INVERSION",
                        "Gravity shatters. An ancient violet hexagram blooms beneath the clouds as the sea rises into the sky!",
                        "CTARNIDD OF THE ABYSS", 135, 8.0f, 3.2f, 0f, 120f, 4.5f, 6, 0xFFC080FF, true),
                };
            }
            default -> {
                shots = new Shot[] {
                    new Shot("CHRONICLE", "A Unique Scenario unfolds before you...", "", 100, 5.2f, 1.4f, 140f, 210f, 0f, 0, 0xFF5CE1FF, false)
                };
            }
        }
        active = true;
        if (shots.length > 0 && shots[0].speedLines) {
            SLFAnimeVfxEngine.triggerImpactFlash(shots[0].accentColor, 0.25f, 0.9f);
        }
    }

    public static void tick() {
        if (!active || shots.length == 0) return;
        shotTicks++;
        Shot s = shots[shotIndex];
        if (s.speedLines) {
            SLFAnimeVfxEngine.speedLinesIntensity = Math.max(SLFAnimeVfxEngine.speedLinesIntensity, 0.55f);
        }
        if (shotTicks >= s.durationTicks) {
            advance();
        }
    }

    public static void advance() {
        if (!active) return;
        shotIndex++;
        shotTicks = 0;
        if (shotIndex >= shots.length) {
            String nextDlg = onFinishDialogue;
            finish();
            if (!nextDlg.isEmpty()) {
                SLFDialogueScreen.open(nextDlg);
            }
        } else {
            Shot s = shots[shotIndex];
            SLFAnimeVfxEngine.triggerImpactFlash(s.accentColor, 0.18f, s.speedLines ? 0.9f : 0.25f);
        }
    }

    public static void skip() {
        finish();
    }

    public static void finish() {
        active = false;
        shots = new Shot[0];
        shotIndex = 0;
        shotTicks = 0;
        onFinishDialogue = "";
    }

    public static Shot currentShot() {
        if (!active || shots.length == 0 || shotIndex >= shots.length) return null;
        return shots[shotIndex];
    }

    public static float getShotProgress() {
        Shot s = currentShot();
        if (s == null) return 0f;
        return Mth.clamp((float) shotTicks / Math.max(1, s.durationTicks), 0f, 1f);
    }

    public static void renderOverlay(GuiGraphics g, int w, int h) {
        Shot s = currentShot();
        if (s == null) return;
        float p = getShotProgress();
        float ease = Math.min(1f, shotTicks / 10f);
        int topBar = (int) (h * 0.11f * ease);
        int botBar = (int) (h * 0.14f * ease) + 56;

        // Cinematic anime letterbox
        g.fill(0, 0, w, topBar, 0xEA050810);
        g.fill(0, h - botBar, w, h, 0xEA050810);
        g.fill(0, h - botBar - 2, w, h - botBar, s.accentColor);

        Minecraft mc = Minecraft.getInstance();

        // Big anime Title Card slam when present
        if (!s.titleCard.isEmpty()) {
            float pop = Math.min(1f, shotTicks / 12f);
            int cx = w / 2;
            int cy = h / 2 - 22;
            int bw = Math.min(w - 60, mc.font.width(s.titleCard) * 2 + 64);
            g.fill(cx - bw / 2, cy - 22, cx + bw / 2, cy + 20, (int) (pop * 0xCC) << 24 | 0x090F1C);
            g.fill(cx - bw / 2, cy - 22, cx + bw / 2, cy - 20, s.accentColor);
            g.fill(cx - bw / 2, cy + 18, cx + bw / 2, cy + 20, s.accentColor);
            g.pose().pushPose();
            g.pose().translate(cx, cy - 6, 0);
            g.pose().scale(1.65f, 1.65f, 1f);
            g.drawCenteredString(mc.font, s.titleCard, 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
        }

        // Stylized portrait badge + speaker + typewriter caption
        int boxX = Math.max(24, w / 2 - 260);
        int boxY = h - botBar + 10;
        drawPortrait(g, boxX, boxY, 44, s.portraitKind, s.accentColor);
        int textX = boxX + (s.portraitKind > 0 ? 58 : 0);
        int maxW = Math.min(460, w - textX - 24);

        g.drawString(mc.font, s.speaker, textX, boxY + 2, s.accentColor, true);
        int chars = Math.min(s.subtitle.length(), shotTicks * 2 + 8);
        String shown = s.subtitle.substring(0, chars);
        g.drawWordWrap(mc.font, Component.literal(shown), textX, boxY + 15, maxW, 0xFFF2F6FA);

        String counter = "Shot " + (shotIndex + 1) + "/" + shots.length + "   [SPACE / ENTER] Next   [ESC] Skip";
        g.drawString(mc.font, counter, textX, h - 18, 0xFF9FB4C8, false);
        if (p > 0.0f) {
            int barW = Math.min(maxW, 200);
            g.fill(textX, h - 25, textX + barW, h - 23, 0x55FFFFFF);
            g.fill(textX, h - 25, textX + (int) (barW * p), h - 23, s.accentColor);
        }
    }

    /** Crisp stylized geometric anime character portrait (Sunraku, Emul, Vysache, Colossi). */
    public static void drawPortrait(GuiGraphics g, int x, int y, int sz, int kind, int accent) {
        if (kind == 0) return;
        g.fill(x - 1, y - 1, x + sz + 1, y + sz + 1, accent);
        g.fill(x, y, x + sz, y + sz, 0xFF101828);
        int cx = x + sz / 2;
        switch (kind) {
            case 1 -> { // Sunraku Bird Mask
                g.fill(cx - 12, y + 10, cx + 12, y + 34, 0xFF2E8FE2);
                g.fill(cx - 6, y + 6, cx + 6, y + 12, 0xFF1E66B8);
                g.fill(cx - 8, y + 18, cx - 2, y + 22, 0xFFFFFFFF);
                g.fill(cx + 2, y + 18, cx + 8, y + 22, 0xFFFFFFFF);
                g.fill(cx - 4, y + 24, cx + 4, y + 38, 0xFFFFCA46);
            }
            case 2 -> { // Emul (Vorpal Bunny + top hat + ruby eyes)
                g.fill(cx - 10, y + 4, cx + 10, y + 16, 0xFF242030);
                g.fill(cx - 13, y + 14, cx + 13, y + 16, 0xFFFFCF5E);
                g.fill(cx - 11, y + 16, cx + 11, y + 34, 0xFFFFF8F2);
                g.fill(cx - 7, y + 22, cx - 3, y + 27, 0xFFE63058);
                g.fill(cx + 3, y + 22, cx + 7, y + 27, 0xFFE63058);
                g.fill(cx - 10, y + 34, cx + 10, y + sz, 0xFFCC3248);
            }
            case 3 -> { // Vysache (scarred boss bunny + eyepatch)
                g.fill(cx - 12, y + 10, cx + 12, y + 34, 0xFFE6DDD2);
                g.fill(cx - 10, y + 18, cx - 2, y + 24, 0xFF1A161E);
                g.fill(cx + 3, y + 19, cx + 8, y + 24, 0xFFFFB830);
                g.fill(cx - 14, y + 34, cx + 14, y + sz, 0xFF3E302C);
                g.fill(cx - 14, y + 34, cx + 14, y + 37, 0xFFE8B84E);
            }
            case 4 -> { // Lycagon
                g.fill(cx - 13, y + 12, cx + 13, y + 36, 0xFF181E30);
                g.fill(cx - 14, y + 5, cx - 6, y + 15, 0xFF28324E);
                g.fill(cx + 6, y + 5, cx + 14, y + 15, 0xFF28324E);
                g.fill(cx - 9, y + 20, cx - 3, y + 24, 0xFF42F0FF);
                g.fill(cx + 3, y + 20, cx + 9, y + 24, 0xFF42F0FF);
            }
            case 5 -> { // Wezaemon
                g.fill(cx - 16, y + 6, cx + 16, y + 11, 0xFFFFCF5E);
                g.fill(cx - 11, y + 12, cx + 11, y + 36, 0xFFD2DCEB);
                g.fill(cx - 8, y + 20, cx + 8, y + 24, 0xFF7CEEFF);
            }
            case 6 -> { // Ctarnidd
                g.fill(cx - 14, y + 8, cx + 14, y + 36, 0xFF4A428A);
                g.fill(cx - 6, y + 18, cx + 6, y + 28, 0xFFFFD85C);
                g.fill(cx - 2, y + 20, cx + 2, y + 26, 0xFF181228);
            }
        }
    }

    private SLFCutsceneEngine() {}
}
