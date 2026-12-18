package com.hastemod.client;

import com.hastemod.HasteMod;
import com.hastemod.core.HasteRunState;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = HasteMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class HasteHudOverlay {

    public static final IGuiOverlay OVERLAY = (gui, gfx, partialTick, w, h) -> {
        HasteRunState state = HasteClientController.STATE;
        if (!state.active) return;

        Font font = Minecraft.getInstance().font;

        // 1. Radial screen motion blur & dynamic speed lines!
        renderMotionBlurAndEffects(gfx, state, w, h);

        // 2. Top-left: Bold red speed readout (e.g. "131 m/s") + Diamond Rank Badge (S/A/B/C/D/E)
        String speedStr = String.format("%.0f", state.speed);
        gfx.pose().pushPose();
        gfx.pose().translate(16, 14, 0);
        gfx.pose().scale(1.85f, 1.85f, 1.0f);
        gfx.drawString(font, speedStr, 0, 0, 0xFFFF2F3A, true);
        gfx.pose().popPose();
        gfx.drawString(font, "m/s", 18 + font.width(speedStr) * 2 - 4, 21, 0xFFFF7A80, true);

        // Diamond Rank Badge below speed
        int rx = 28, ry = 46;
        gfx.pose().pushPose();
        gfx.pose().translate(rx, ry, 0);
        gfx.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(45.0f));
        gfx.fill(-12, -12, 12, 12, 0xCC10141B);
        gfx.fill(-10, -10, 10, 10, 0xFF000000 | (state.getRankColor() & 0xFFFFFF));
        gfx.fill(-8, -8, 8, 8, 0xEE11161F);
        gfx.pose().popPose();
        String rank = state.getRankLetter();
        gfx.drawString(font, rank, rx - font.width(rank) / 2, ry - 4, state.getRankColor(), true);

        // Biome / Shard pill tag (clean compact top-center)
        String shardLabel = state.biome.displayName + "  ·  Shard " + state.shardNumber;
        int slw = font.width(shardLabel);
        gfx.fill(w / 2 - slw / 2 - 10, 10, w / 2 + slw / 2 + 10, 26, 0x7710151F);
        gfx.drawString(font, shardLabel, w / 2 - slw / 2, 14, 0xFFEAF7FF, true);
        // Slim shard progress bar beneath label
        int progW = 140;
        float prog = (float) Math.max(0.0, Math.min(1.0, state.progressZ / state.shardLength));
        gfx.fill(w / 2 - progW / 2, 28, w / 2 + progW / 2, 31, 0x7710151F);
        gfx.fill(w / 2 - progW / 2, 28, w / 2 - progW / 2 + Math.round(progW * prog), 31, 0xFF47EBFF);

        // 3. Top-right: Cyan Spark crystal counter + "+x" bonus popup (matching images 1, 3, 5!)
        String sparksStr = String.valueOf(state.sparks);
        int spX = w - 20 - font.width(sparksStr) * 2;
        gfx.drawString(font, "◆", spX - 18, 16, 0xFF39F3FF, true);
        gfx.pose().pushPose();
        gfx.pose().translate(spX, 13, 0);
        gfx.pose().scale(1.6f, 1.6f, 1.0f);
        gfx.drawString(font, sparksStr, 0, 0, 0xFF6CF7FF, true);
        gfx.pose().popPose();
        if (state.sparkPopupTimer > 0 && state.lastSparkBonus > 0) {
            gfx.drawString(font, "+" + state.lastSparkBonus, w - 38, 33, 0xFFFFE352, true);
        }

        // 4. Center-lower Landing Rating Popup ("PERFECT!", "GREAT!", "BOOST!", "SHARD CLEAR!")
        if (state.ratingTimer > 0 && !state.ratingText.isEmpty()) {
            float sc = state.ratingScale * (0.95f + 0.15f * (state.ratingTimer / 38.0f));
            int rw = font.width(state.ratingText);
            gfx.pose().pushPose();
            gfx.pose().translate(w / 2.0f, h - 102, 0);
            gfx.pose().scale(sc * 1.45f, sc * 1.45f, 1.0f);
            gfx.drawString(font, state.ratingText, -rw / 2, -4, state.ratingColor, true);
            gfx.pose().popPose();
        }

        // 5. Bottom-center: Classic Haste Slim Energy Bar + Red Boost/Integrity Bar + Hearts + [R][G][Z][C]
        int barW = 196;
        int barX = w / 2 - barW / 2;
        int energyY = h - 72;
        float ePct = (float) Math.max(0.0, Math.min(1.0, state.energy / state.maxEnergy));
        gfx.fill(barX - 1, energyY - 1, barX + barW + 1, energyY + 5, 0xBB101218);
        gfx.fill(barX, energyY, barX + Math.round(barW * ePct), energyY + 4, 0xFFFFD832);

        int boostY = h - 62;
        float bPct = (float) Math.max(0.0, Math.min(1.0, state.speed / 190.0));
        gfx.fill(barX - 1, boostY - 1, barX + barW + 1, boostY + 5, 0xBB101218);
        gfx.fill(barX, boostY, barX + Math.round(barW * bPct), boostY + 4, 0xFFFF3A52);

        // Hearts row
        StringBuilder heartsSb = new StringBuilder();
        for (int i = 0; i < state.maxHearts; i++) {
            heartsSb.append(i < state.hearts ? "❤ " : "♡ ");
        }
        String hs = heartsSb.toString().trim();
        gfx.drawString(font, hs, w / 2 - font.width(hs) / 2, h - 52, 0xFFFF3B54, true);

        // Ability Key Slots: R, G, Z, C
        int slotSize = 24;
        int gap = 8;
        int totalW = slotSize * 4 + gap * 3;
        int sx = w / 2 - totalW / 2;
        int sy = h - 38;
        drawSlot(gfx, font, sx, sy, slotSize, "R", state.boardActive ? 1.0f : 0.0f, 0.0f, 0xFF47EBFF, "Board");
        drawSlot(gfx, font, sx + (slotSize + gap), sy, slotSize, "G", state.grappleActive ? 1.0f : 0.0f,
                state.grappleCooldown / (float) state.grappleMaxCooldown, 0xFFFFCA3A, "Grapple");
        drawSlot(gfx, font, sx + (slotSize + gap) * 2, sy, slotSize, "Z", state.hourglassTicks > 0 ? 1.0f : 0.0f,
                state.hourglassCooldown / (float) state.hourglassMaxCooldown, 0xFFC16EFF, "Slow");
        drawSlot(gfx, font, sx + (slotSize + gap) * 3, sy, slotSize, "C", state.overdriveTicks > 0 ? 1.0f : 0.0f,
                state.overdriveCooldown / (float) state.overdriveMaxCooldown, 0xFFFF8F2B, "Boost");
        String hint = "W/S Pace  ·  A/D Carve  ·  Space/Shift Dive  ·  H Exit";
        gfx.drawString(font, hint, w / 2 - font.width(hint) / 2, h - 10, 0xCCFFFFFF, true);
    };

    private static void drawSlot(GuiGraphics gfx, Font font, int x, int y, int size,
                                 String key, float activeGlow, float cooldownPct, int accentColor, String label) {
        int bg = activeGlow > 0.1f ? ((0xAA << 24) | (accentColor & 0xFFFFFF)) : 0x99121620;
        gfx.fill(x, y, x + size, y + size, bg);
        // Border
        gfx.fill(x, y, x + size, y + 1, accentColor);
        gfx.fill(x, y + size - 1, x + size, y + size, accentColor);
        gfx.fill(x, y, x + 1, y + size, accentColor);
        gfx.fill(x + size - 1, y, x + size, y + size, accentColor);
        // Cooldown curtain
        if (cooldownPct > 0.01f) {
            int ch = Math.round(size * Math.min(1.0f, cooldownPct));
            gfx.fill(x + 1, y + size - ch, x + size - 1, y + size - 1, 0xAA000000);
        }
        gfx.drawString(font, key, x + size / 2 - font.width(key) / 2, y + 8, 0xFFFFFFFF, true);
    }

    private static void renderMotionBlurAndEffects(GuiGraphics gfx, HasteRunState state, int w, int h) {
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float speedLines = state.speedLinesIntensity;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        Matrix4f mat = gfx.pose().last().pose();

        // Radial speed streaks / pseudo motion blur around viewport perimeter
        if (speedLines > 0.08f || state.boostFlashTicks > 0) {
            float strength = Math.min(1.0f, speedLines + (state.boostFlashTicks > 0 ? 0.45f : 0.0f));
            int lineCount = 18;
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i < lineCount; i++) {
                float angle = (float) (i * (Math.PI * 2.0 / lineCount) + state.animTime * 0.8);
                float flicker = 0.45f + 0.55f * (float) Math.abs(Math.sin(state.animTime * 19.0 + i * 2.7));
                float rIn = Math.min(w, h) * (0.58f - strength * 0.08f);
                float rOut = Math.max(w, h) * 0.78f;
                float dx = (float) Math.cos(angle);
                float dy = (float) Math.sin(angle);
                float px = -dy;
                float py = dx;
                float halfW = (1.2f + strength * 2.8f) * flicker;
                int alpha = Math.round(strength * flicker * 42);
                int rgb = (state.boostFlashTicks > 0 && i % 3 == 0) ? 0xFFE35A : (i % 4 == 0 ? 0x7DF4FF : 0xFFFFFF);
                int cOut = (alpha << 24) | rgb;
                int cIn = (0x00 << 24) | rgb;

                buf.vertex(mat, cx + dx * rIn - px * 0.5f, cy + dy * rIn - py * 0.5f, 0).color((cIn >> 16) & 255, (cIn >> 8) & 255, cIn & 255, 0).endVertex();
                buf.vertex(mat, cx + dx * rIn + px * 0.5f, cy + dy * rIn + py * 0.5f, 0).color((cIn >> 16) & 255, (cIn >> 8) & 255, cIn & 255, 0).endVertex();
                buf.vertex(mat, cx + dx * rOut + px * halfW, cy + dy * rOut + py * halfW, 0).color((cOut >> 16) & 255, (cOut >> 8) & 255, cOut & 255, alpha).endVertex();
                buf.vertex(mat, cx + dx * rOut - px * halfW, cy + dy * rOut - py * halfW, 0).color((cOut >> 16) & 255, (cOut >> 8) & 255, cOut & 255, alpha).endVertex();
            }
            tess.end();
        }

        // Subtle Wraith's Hourglass violet-cyan screen tint
        if (state.hourglassTicks > 0) {
            gfx.fill(0, 0, w, h, 0x227D38FF);
        }

        // Golden flash on Perfect Landing or Boost Ring
        if (state.perfectFlash > 0.02f) {
            int a = Math.round(state.perfectFlash * 28);
            gfx.fill(0, 0, w, h, (a << 24) | 0xFFE86E);
        }

        // Red edge warning when Universal Collapse closes in
        if (state.collapseWarning > 0.04f) {
            int a = Math.round(state.collapseWarning * 95);
            gfx.fill(0, 0, w, 14, (a << 24) | 0xFF1F44);
            gfx.fill(0, h - 14, w, h, (a << 24) | 0xFF1F44);
            gfx.fill(0, 0, 14, h, (a << 24) | 0xFF1F44);
            gfx.fill(w - 14, 0, w, h, (a << 24) | 0xFF1F44);
        }

        RenderSystem.disableBlend();
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("haste_hud", OVERLAY);
    }
}
