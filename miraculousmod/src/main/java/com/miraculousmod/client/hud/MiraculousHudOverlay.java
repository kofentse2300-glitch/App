package com.miraculousmod.client.hud;

import com.miraculousmod.client.ClientState;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.item.MiraculousJewelItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Clean Parisian/anime-styled HUD:
 *  - Subtle transform prompt when carrying a jewel untransformed
 *  - Bottom-right active hero panel with R / Z / G cooldown bars & armed power indicator
 *  - Right-center live Combo Counter, Rank, Decay bar & Combo Cooldown recovery bar
 *  - Full cinematic letterbox bars, luminous color flash & catchphrase banner during cutscenes
 */
public final class MiraculousHudOverlay implements IGuiOverlay {
    public static final MiraculousHudOverlay INSTANCE = new MiraculousHudOverlay();

    @Override
    public void render(ForgeGui gui, GuiGraphics gg, float partialTick, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Font font = mc.font;

        // 1. Cutscene overlay (letterbox bars + flash + catchphrase banner)
        if (ClientState.cutsceneTicks > 0 && ClientState.cutsceneType != null) {
            MiraculousType ct = ClientState.cutsceneType;
            float prog = 1.0f - (float) ClientState.cutsceneTicks / ClientState.cutsceneTotal;
            float env = prog < 0.14f ? prog / 0.14f : (prog > 0.84f ? (1f - prog) / 0.16f : 1f);
            env = Mth.clamp(env, 0f, 1f);
            boolean full = ClientState.isFullTransformCutscene();

            if (full) {
                int barH = (int) (h * 0.11f * env);
                if (barH >= 2) {
                    gg.fill(0, 0, w, barH, 0xE60B0A10);
                    gg.fill(0, h - barH, w, h, 0xE60B0A10);
                    int accent = 0xFF000000 | ct.getGlowColor();
                    gg.fill(0, barH - 2, w, barH, accent);
                    gg.fill(0, h - barH, w, h - barH + 2, accent);
                }
            }

            if (!ClientState.cutsceneBanner.isEmpty()) {
                String text = ClientState.cutsceneBanner;
                int tw = font.width(text);
                int bx = (w - tw) / 2;
                int by = full ? (int) (h * 0.78f) : (int) (h * 0.22f);
                int bgAlpha = (int) (env * 195);
                int glowAlpha = (int) (env * 255);
                if (glowAlpha > 8) {
                    gg.fill(bx - 18, by - 8, bx + tw + 18, by + 16, (bgAlpha << 24) | 0x0E0D14);
                    gg.fill(bx - 18, by + 14, bx + tw + 18, by + 16, (glowAlpha << 24) | ct.getGlowColor());
                    gg.drawString(font, text, bx, by, (glowAlpha << 24) | 0xFFFFFF, true);
                }
            }
        }

        // Brief radial-feel impact screen flash
        if (ClientState.shakeTicks > 0 && ClientState.flashColor != 0) {
            float f = (float) ClientState.shakeTicks / ClientState.shakeMaxTicks;
            int a = (int) (f * f * 85f);
            if (a > 2) gg.fill(0, 0, w, h, (a << 24) | (ClientState.flashColor & 0xFFFFFF));
        }

        MiraculousType active = ClientState.activeType;
        if (active == null) {
            // Quiet transform prompt if holding a Miraculous jewel
            if (mc.player.getMainHandItem().getItem() instanceof MiraculousJewelItem j) {
                String msg = "[C] Transform — " + j.getMiraculousType().getHeroName();
                int tw = font.width(msg);
                gg.fill(14, h - 28, 26 + tw, h - 12, 0xB80E0D14);
                gg.drawString(font, msg, 20, h - 24, 0xFFF4EBD0, false);
            }
            return;
        }

        int accent = active.getGlowColor();
        if (active == MiraculousType.DRAGON) accent = ClientState.dragonStance.getPrimaryColor();

        // 2. Bottom-right Ability Bar (R, Z, G + Active Hero label)
        int cardW = 104, cardH = 22, gap = 4;
        int startX = w - cardW - 14;
        int baseY = h - 14 - (cardH * 3 + gap * 2);

        String header = active == MiraculousType.DRAGON
            ? active.getHeroName() + " · " + ClientState.dragonStance.getDisplayName()
            : active.getHeroName();
        gg.drawString(font, header, startX + cardW - font.width(header), baseY - 13, 0xFF000000 | accent, true);

        drawAbilitySlot(gg, font, startX, baseY, cardW, cardH, "R", active.getAbilityRName(), ClientState.cdR, ClientState.maxR, accent, false);
        drawAbilitySlot(gg, font, startX, baseY + cardH + gap, cardW, cardH, "Z", active.getAbilityZName(), ClientState.cdZ, ClientState.maxZ, accent, false);
        boolean gArmed = (ClientState.armedFlags & 3) != 0;
        drawAbilitySlot(gg, font, startX, baseY + (cardH + gap) * 2, cardW, cardH, "G", active.getAbilityGName(), ClientState.cdG, ClientState.maxG, accent, gArmed);

        // Hover gauge for Bee & Butterfly
        if ((active == MiraculousType.BEE || active == MiraculousType.BUTTERFLY) && ClientState.hoverTicks < 50) {
            int gy = baseY - 19;
            float hf = Mth.clamp(ClientState.hoverTicks / 60f, 0f, 1f);
            gg.fill(startX, gy, startX + cardW, gy + 3, 0x99000000);
            gg.fill(startX, gy, startX + (int) (cardW * hf), gy + 3, 0xFF000000 | accent);
        }

        // 3. Right-center Dynamic Combo Counter & Combo Cooldown Bar
        if (ClientState.chainCount > 0 || ClientState.comboCd > 0) {
            int cx = w - 128;
            int cy = h / 2 - 26;
            if (ClientState.chainCount > 0) {
                String rank = ClientState.getRank();
                String hits = ClientState.chainCount + " HIT";
                int pop = ClientState.comboPopTicks > 0 ? 2 : 0;
                gg.drawString(font, rank, cx + 110 - font.width(rank), cy - 12 - pop, 0xFF000000 | accent, true);
                gg.drawString(font, hits, cx + 110 - font.width(hits), cy, 0xFFFFFFFF, true);

                float df = Mth.clamp((float) ClientState.decayTicks / ClientState.decayMax, 0f, 1f);
                gg.fill(cx, cy + 12, cx + 110, cy + 16, 0xB80E0D14);
                gg.fill(cx, cy + 12, cx + (int) (110 * df), cy + 16, 0xFF000000 | accent);
            }
            if (ClientState.comboCd > 0) {
                float cf = Mth.clamp((float) ClientState.comboCd / ClientState.comboCdMax, 0f, 1f);
                String cdTxt = String.format("Combo CD %.1fs", ClientState.comboCd / 20f);
                gg.drawString(font, cdTxt, cx + 110 - font.width(cdTxt), cy + 20, 0xFFFFB4A2, false);
                gg.fill(cx, cy + 31, cx + 110, cy + 34, 0xB80E0D14);
                gg.fill(cx, cy + 31, cx + (int) (110 * cf), cy + 34, 0xFFFF6B6B);
            }
        }
    }

    private static void drawAbilitySlot(GuiGraphics gg, Font font, int x, int y, int w, int h,
                                        String key, String name, int cd, int maxCd, int accent, boolean armed) {
        gg.fill(x, y, x + w, y + h, armed ? 0xDD2B220A : 0xB80E0D14);
        if (cd > 0) {
            float f = Mth.clamp((float) cd / Math.max(1, maxCd), 0f, 1f);
            gg.fill(x, y, x + (int) (w * f), y + h, 0x66000000 | (accent & 0xFFFFFF));
        } else {
            gg.fill(x, y + h - 2, x + w, y + h, 0xFF000000 | accent);
        }
        gg.drawString(font, key, x + 6, y + 7, cd > 0 ? 0xFF888899 : (0xFF000000 | accent), true);
        String label = armed ? "ARMED!" : (cd > 0 ? String.format("%.1fs", cd / 20f) : trim(font, name, w - 28));
        gg.drawString(font, label, x + 20, y + 7, armed ? 0xFFFFE65C : (cd > 0 ? 0xFFCCCCCC : 0xFFF5F3EF), false);
    }

    private static String trim(Font font, String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        while (s.length() > 3 && font.width(s + "..") > maxW) s = s.substring(0, s.length() - 1);
        return s + "..";
    }
}
