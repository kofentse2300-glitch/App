package com.miraculousmod.client.hud;

import com.miraculousmod.client.ClientState;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.item.MiraculousJewelItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Dynamic Parisian/anime-styled HUD:
 *  - Subtle transform prompt when carrying a jewel untransformed
 *  - High-energy transformation cutscene overlay: animated letterbox bars, radiating anime
 *    speed-lines, pulsing themed edge vignette, 2.2x bouncing catchphrase & [Space] Skip hint
 *  - Bottom-right active hero panel with R / Z / G cooldown bars, [HOLD] swing & armed cues
 *  - Right-center live Combo Counter, Rank, Decay bar & snappy Combo Cooldown bar
 */
public final class MiraculousHudOverlay implements IGuiOverlay {
    public static final MiraculousHudOverlay INSTANCE = new MiraculousHudOverlay();

    @Override
    public void render(ForgeGui gui, GuiGraphics gg, float partialTick, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Font font = mc.font;

        // 1. High-energy cutscene overlay
        if (ClientState.cutsceneTicks > 0 && ClientState.cutsceneType != null) {
            renderCutsceneOverlay(gg, font, w, h, partialTick);
        }

        // Brief impact screen flash
        if (ClientState.shakeTicks > 0 && ClientState.flashColor != 0) {
            float f = (float) ClientState.shakeTicks / ClientState.shakeMaxTicks;
            int a = (int) (f * f * 96f);
            if (a > 2) gg.fill(0, 0, w, h, (a << 24) | (ClientState.flashColor & 0xFFFFFF));
        }

        MiraculousType active = ClientState.activeType;
        if (active == null) {
            if (mc.player.getMainHandItem().getItem() instanceof MiraculousJewelItem j) {
                String msg = "[C] Transform — " + j.getMiraculousType().getHeroName();
                int tw = font.width(msg);
                gg.fill(14, h - 28, 26 + tw, h - 12, 0xC40E0D14);
                gg.drawString(font, msg, 20, h - 24, 0xFFF4EBD0, false);
            }
            return;
        }

        int accent = active.getGlowColor();
        if (active == MiraculousType.DRAGON) accent = ClientState.dragonStance.getPrimaryColor();

        // 2. Bottom-right Ability Bar (R, Z, G + Active Hero label)
        int cardW = 114, cardH = 22, gap = 4;
        int startX = w - cardW - 14;
        int baseY = h - 14 - (cardH * 3 + gap * 2);

        String header = active == MiraculousType.DRAGON
            ? active.getHeroName() + " · " + ClientState.dragonStance.getDisplayName()
            : active.getHeroName();
        gg.drawString(font, header, startX + cardW - font.width(header), baseY - 13, 0xFF000000 | accent, true);

        String rName = active.getAbilityRName();
        if (active == MiraculousType.LADYBUG || active == MiraculousType.BEE) {
            rName = ClientState.swingActive ? "SWINGING!" : "[Hold] " + (active == MiraculousType.LADYBUG ? "Sky-Swing" : "Top-Zip");
        } else if (active == MiraculousType.DRAGON) {
            rName = (ClientState.hasFlag(PlayerMiraculousState.FLAG_WIND_FORM) || ClientState.hasFlag(PlayerMiraculousState.FLAG_WATER_FORM))
                ? "ACTIVE [R]" : ClientState.dragonStance.getDisplayName();
        }
        boolean rActive = ClientState.swingActive
            || ClientState.hasFlag(PlayerMiraculousState.FLAG_WIND_FORM)
            || ClientState.hasFlag(PlayerMiraculousState.FLAG_WATER_FORM);
        drawAbilitySlot(gg, font, startX, baseY, cardW, cardH, "R", rName, ClientState.cdR, ClientState.maxR, accent, rActive);
        drawAbilitySlot(gg, font, startX, baseY + cardH + gap, cardW, cardH, "Z", active.getAbilityZName(), ClientState.cdZ, ClientState.maxZ, accent, false);

        boolean gArmed = ClientState.hasFlag(PlayerMiraculousState.FLAG_CATACLYSM)
            || ClientState.hasFlag(PlayerMiraculousState.FLAG_VENOM)
            || ClientState.hasFlag(PlayerMiraculousState.FLAG_LUCKY_CHARM_ARMED);
        String gLabel = active.getAbilityGName();
        if (ClientState.hasFlag(PlayerMiraculousState.FLAG_LUCKY_CHARM_ARMED)) {
            gLabel = "MIRACULOUS!";
        }
        drawAbilitySlot(gg, font, startX, baseY + (cardH + gap) * 2, cardW, cardH, "G", gLabel, ClientState.cdG, ClientState.maxG, accent, gArmed);

        // Flight/hover gauge for Bee, Butterfly & Peacock
        if ((active == MiraculousType.BEE || active == MiraculousType.BUTTERFLY || active == MiraculousType.PEACOCK)
            && ClientState.hoverTicks < 118) {
            int gy = baseY - 19;
            float hf = Mth.clamp(ClientState.hoverTicks / 120f, 0f, 1f);
            gg.fill(startX, gy, startX + cardW, gy + 3, 0x99000000);
            gg.fill(startX, gy, startX + (int) (cardW * hf), gy + 3, 0xFF000000 | accent);
        }

        // 3. Right-center Dynamic Combo Counter & snappy Combo Cooldown Bar
        if (ClientState.chainCount > 0 || ClientState.comboCd > 0) {
            int cx = w - 134;
            int cy = h / 2 - 26;
            if (ClientState.chainCount > 0) {
                String rank = ClientState.getRank();
                String hits = ClientState.chainCount + " HIT";
                int pop = ClientState.comboPopTicks > 0 ? 2 : 0;
                gg.drawString(font, rank, cx + 116 - font.width(rank), cy - 12 - pop, 0xFF000000 | accent, true);
                gg.drawString(font, hits, cx + 116 - font.width(hits), cy, 0xFFFFFFFF, true);
                float df = Mth.clamp((float) ClientState.decayTicks / ClientState.decayMax, 0f, 1f);
                gg.fill(cx, cy + 12, cx + 116, cy + 16, 0xB80E0D14);
                gg.fill(cx, cy + 12, cx + (int) (116 * df), cy + 16, 0xFF000000 | accent);
            }
            if (ClientState.comboCd > 0) {
                float cf = Mth.clamp((float) ClientState.comboCd / ClientState.comboCdMax, 0f, 1f);
                String cdTxt = String.format("CD %.1fs", ClientState.comboCd / 20f);
                gg.drawString(font, cdTxt, cx + 116 - font.width(cdTxt), cy + 20, 0xFFFFC2A8, false);
                gg.fill(cx, cy + 31, cx + 116, cy + 34, 0xB80E0D14);
                gg.fill(cx, cy + 31, cx + (int) (116 * cf), cy + 34, 0xFFFF6B6B);
            }
        }
    }

    private static void renderCutsceneOverlay(GuiGraphics gg, Font font, int w, int h, float partialTick) {
        MiraculousType ct = ClientState.cutsceneType;
        float p = 1.0f - ((float) ClientState.cutsceneTicks - partialTick) / ClientState.cutsceneTotal;
        p = Mth.clamp(p, 0f, 1f);
        float env = p < 0.12f ? p / 0.12f : (p > 0.86f ? (1f - p) / 0.14f : 1f);
        env = Mth.clamp(env, 0f, 1f);
        boolean full = ClientState.isFullTransformCutscene();
        int glow = ct.getGlowColor() & 0xFFFFFF;
        int prim = ct.getPrimaryColor() & 0xFFFFFF;

        if (full) {
            // Pulsing themed edge glow vignette
            float pulse = 0.55f + 0.45f * Mth.sin(p * Mth.PI * 8f);
            int vigA = (int) (env * pulse * 68f);
            if (vigA > 3) {
                gg.fillGradient(0, 0, w, h / 3, (vigA << 24) | prim, 0x00000000);
                gg.fillGradient(0, h - h / 3, w, h, 0x00000000, (vigA << 24) | glow);
            }

            // Radiant rotating anime speed-lines around screen edges!
            int cx = w / 2, cy = h / 2;
            int outerR = (int) Math.hypot(cx, cy) + 24;
            int innerR = (int) (Math.min(w, h) * (0.34f + 0.06f * Mth.sin(p * Mth.PI * 10f)));
            int rays = 24;
            int rayAlpha = (int) (env * 105f);
            if (rayAlpha > 4) {
                PoseStack ps = gg.pose();
                for (int i = 0; i < rays; i++) {
                    float deg = i * (360f / rays) + p * 185f;
                    int thick = (i % 3 == 0) ? 3 : 1;
                    int rStart = innerR + ((i * 37) % 42);
                    int col = (i % 2 == 0) ? ((rayAlpha << 24) | glow) : (((rayAlpha * 3 / 4) << 24) | 0xFFFFFF);
                    ps.pushPose();
                    ps.translate(cx, cy, 0);
                    ps.mulPose(Axis.ZP.rotationDegrees(deg));
                    gg.fill(rStart, -thick, outerR, thick, col);
                    ps.popPose();
                }
            }

            // White flash pop on mask-wipe beat (~p=0.71)
            float maskDist = Math.abs(p - 0.71f);
            if (maskDist < 0.09f) {
                int fa = (int) ((1f - maskDist / 0.09f) * 145f);
                gg.fill(0, 0, w, h, (fa << 24) | 0xFFFFFF);
            }

            // Crisp cinematic letterbox bars
            int barH = (int) (h * 0.105f * env);
            if (barH >= 2) {
                gg.fill(0, 0, w, barH, 0xEE09080E);
                gg.fill(0, h - barH, w, h, 0xEE09080E);
                gg.fill(0, barH - 2, w, barH, 0xFF000000 | glow);
                gg.fill(0, h - barH, w, h - barH + 2, 0xFF000000 | glow);
            }
        }

        // Bold bouncing catchphrase banner
        if (!ClientState.cutsceneBanner.isEmpty()) {
            String text = ClientState.cutsceneBanner;
            float scale = full ? (2.15f + (p < 0.16f ? (1f - p / 0.16f) * 0.85f : 0f)) : 1.55f;
            int tw = font.width(text);
            int glowAlpha = (int) (env * 255f);
            if (glowAlpha > 8) {
                float anchorY = full ? h * 0.77f : h * 0.21f;
                PoseStack ps = gg.pose();
                ps.pushPose();
                ps.translate(w / 2f, anchorY, 0);
                ps.scale(scale, scale, 1f);
                int bgA = (int) (env * 175f);
                gg.fill(-tw / 2 - 10, -7, tw / 2 + 10, 11, (bgA << 24) | 0x0B0A12);
                gg.fill(-tw / 2 - 10, 9, tw / 2 + 10, 11, (glowAlpha << 24) | glow);
                gg.drawString(font, text, -tw / 2, -2, (glowAlpha << 24) | 0xFFFFFF, true);
                ps.popPose();
            }
        }

        if (full && ClientState.getCutsceneElapsed() >= MiraculousType.CUTSCENE_SKIP_TICK) {
            String hint = "[Space] Skip";
            gg.drawString(font, hint, w - font.width(hint) - 12, h - 14, 0xCCECE8F4, false);
        }
    }

    private static void drawAbilitySlot(GuiGraphics gg, Font font, int x, int y, int w, int h,
                                        String key, String name, int cd, int maxCd, int accent, boolean armed) {
        gg.fill(x, y, x + w, y + h, armed ? 0xDD352708 : 0xBC0E0D14);
        if (cd > 0 && !armed) {
            float f = Mth.clamp((float) cd / Math.max(1, maxCd), 0f, 1f);
            gg.fill(x, y, x + (int) (w * f), y + h, 0x66000000 | (accent & 0xFFFFFF));
        } else {
            gg.fill(x, y + h - 2, x + w, y + h, armed ? 0xFFFFE65C : (0xFF000000 | accent));
        }
        gg.drawString(font, key, x + 6, y + 7, (cd > 0 && !armed) ? 0xFF888899 : (0xFF000000 | accent), true);
        String label = armed ? trim(font, name, w - 28) : (cd > 0 ? String.format("%.1fs", cd / 20f) : trim(font, name, w - 28));
        gg.drawString(font, label, x + 20, y + 7, armed ? 0xFFFFE65C : (cd > 0 ? 0xFFCCCCCC : 0xFFF5F3EF), false);
    }

    private static String trim(Font font, String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        while (s.length() > 3 && font.width(s + "..") > maxW) s = s.substring(0, s.length() - 1);
        return s + "..";
    }
}
