package com.jujutsukaisen.client.hud;

import com.jujutsukaisen.capability.AbilitySlot;
import com.jujutsukaisen.capability.CursedTechnique;
import com.jujutsukaisen.capability.JujutsuDataClient;
import com.jujutsukaisen.capability.PlayerJujutsuData;
import com.jujutsukaisen.client.camera.CameraEffectsManager;
import com.jujutsukaisen.client.domain.ClientDomainState;
import com.jujutsukaisen.domain.DomainMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Clean, anime-inspired Jujutsu HUD:
 * - Cinematic world darkening and top/bottom letterbox bars during Domain Expansion cutscenes
 * - Brief high-contrast Impact Frame flash on Black Flash / heavy ultimates
 * - Minimal Cursed Energy gauge, Technique label, active state label, and keybind cooldown indicators
 */
public final class JujutsuHudOverlay implements IGuiOverlay {
    public static final JujutsuHudOverlay INSTANCE = new JujutsuHudOverlay();

    private static final AbilitySlot[] HUD_SLOTS = {
            AbilitySlot.ABILITY_R,
            AbilitySlot.ABILITY_Z,
            AbilitySlot.ABILITY_G,
            AbilitySlot.ABILITY_X,
            AbilitySlot.STATE_O,
            AbilitySlot.DOMAIN_C
    };

    private JujutsuHudOverlay() {}

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        // 1. World darkening overlay during cutscene
        float darken = CameraEffectsManager.getWorldDarkenAmount();
        if (darken > 0.01F) {
            int alpha = Math.min(200, (int) (darken * 255.0F));
            g.fill(0, 0, screenWidth, screenHeight, (alpha << 24) | 0x05030A);
        }

        // 2. Impact frame high-contrast anime flash (2-4 ticks)
        int impactTicks = CameraEffectsManager.getImpactFrameTicks();
        if (impactTicks > 0) {
            int max = Math.max(1, CameraEffectsManager.getImpactFrameDuration());
            boolean invertBlack = (impactTicks % 2 == 0);
            int rgb = invertBlack ? 0x0A0206 : (CameraEffectsManager.getImpactFrameColor() & 0x00FFFFFF);
            int alpha = (int) (Math.min(1.0F, (float) impactTicks / max) * 195.0F);
            g.fill(0, 0, screenWidth, screenHeight, (alpha << 24) | rgb);
        }

        // 3. Cinematic letterbox bars
        float letterbox = CameraEffectsManager.getLetterboxAmount();
        if (letterbox > 0.01F) {
            int barH = Math.round(screenHeight * 0.135F * letterbox);
            g.fill(0, 0, screenWidth, barH, 0xFF000000);
            g.fill(0, screenHeight - barH, screenWidth, screenHeight, 0xFF000000);
            int accent = CameraEffectsManager.getCutsceneAccentColor();
            g.fill(0, barH - 1, screenWidth, barH, (0xAA << 24) | (accent & 0x00FFFFFF));
            g.fill(0, screenHeight - barH, screenWidth, screenHeight - barH + 1, (0xAA << 24) | (accent & 0x00FFFFFF));

            // Sleek anime Domain Expansion title banner centered on bottom letterbox edge
            DomainMath.DomainType interior = ClientDomainState.getActiveInteriorType();
            if (interior != DomainMath.DomainType.NONE) {
                Font f = mc.font;
                String superText = "DOMAIN EXPANSION";
                String titleText = interior.getDisplayName();
                int sx = (screenWidth - f.width(superText)) / 2;
                int tx = (screenWidth - f.width(titleText)) / 2;
                g.drawString(f, superText, sx, barH - 22, 0xCCFFFFFF, true);
                g.drawString(f, titleText, tx, screenHeight - barH + Math.max(4, (barH - 9) / 2), accent, true);
            }
            return;
        }

        // 3b. Active Domain Clash indicator
        if (ClientDomainState.isLocalClashActive()) {
            Font f = mc.font;
            String clashText = "DOMAIN CLASH";
            int cx = (screenWidth - f.width(clashText)) / 2;
            g.drawString(f, clashText, cx, 18, 0xFFFFD86B, true);
        }

        // 4. Compact Cursed Energy bar & technique header
        PlayerJujutsuData data = JujutsuDataClient.getLocal();
        CursedTechnique tech = data.getCursedTechnique();
        Font font = mc.font;

        int barX = 14;
        int barY = screenHeight - 38;
        int barW = 132;
        int barH = 7;

        // Technique title
        int accent = tech.getPrimaryColor();
        g.drawString(font, tech.getDisplayName().toUpperCase(), barX, barY - 12, accent, true);

        // Active state badge text
        String stateLabel = data.getActiveStateLabel();
        if (!stateLabel.isEmpty()) {
            int stateW = font.width(stateLabel);
            g.drawString(font, stateLabel, barX + barW - stateW, barY - 12, 0xFFE8F7FF, true);
        }

        // Gauge track & fill
        g.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xBB0A0D14);
        int fillW = Math.round(barW * data.getCursedEnergyRatio());
        if (fillW > 0) {
            g.fill(barX, barY, barX + fillW, barY + barH, accent);
            g.fill(barX, barY, barX + fillW, barY + 2, 0x88FFFFFF);
        }

        // Keybind cooldown row
        int slotSize = 18;
        int gap = 4;
        int rowY = barY + barH + 5;
        for (int i = 0; i < HUD_SLOTS.length; i++) {
            AbilitySlot slot = HUD_SLOTS[i];
            int sx = barX + i * (slotSize + gap);
            int cd = data.getCooldown(slot);
            boolean ready = cd <= 0;

            g.fill(sx, rowY, sx + slotSize, rowY + 14, ready ? 0xCC111724 : 0xCC261116);
            g.fill(sx, rowY, sx + slotSize, rowY + 1, ready ? accent : 0xFF6A3942);
            String label = ready ? slot.getLabel() : String.valueOf((int) Math.ceil(cd / 20.0));
            int lw = font.width(label);
            g.drawString(font, label, sx + (slotSize - lw) / 2, rowY + 3, ready ? 0xFFF2F6FF : 0xFFFF8899, false);
        }

        // Subtle combo step readout when mid-combo
        if (data.getComboWindowTicks() > 0 && data.getComboStep() > 0) {
            String comboText = data.getComboStep() + " HIT";
            g.drawString(font, comboText, barX + barW + 10, barY - 1, 0xFFFFD86B, true);
        }
    }
}
