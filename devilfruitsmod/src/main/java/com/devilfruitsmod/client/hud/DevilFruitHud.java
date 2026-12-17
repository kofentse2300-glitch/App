package com.devilfruitsmod.client.hud;

import com.devilfruitsmod.client.ClientState;
import com.devilfruitsmod.core.AbilityDef;
import com.devilfruitsmod.core.AbilityRegistry;
import com.devilfruitsmod.core.ComboEngine;
import com.devilfruitsmod.core.GearForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

/**
 * Clean, crisp, minimal anime-editorial HUD:
 *  - During transformation cutscenes: sleek thin 8% letterbox bars + centered title card (no clutter).
 *  - During combat (only if player ate the Gum-Gum Fruit): compact bottom-left form banner,
 *    keybind ability strip with smooth cooldown sweeps, and 4-pip combo counter.
 *  - Brief 2-3 tick subtle anime impact-frame flash on colossal finishers.
 */
public final class DevilFruitHud {
    public static final IGuiOverlay HUD_OVERLAY = (gui, gg, partialTick, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Font font = mc.font;

        // 1. Brief crisp impact-frame accent flash (low-glare alpha so it never blinds)
        if (ClientState.flashTicks > 0) {
            float fp = (ClientState.flashTicks - partialTick) / Math.max(1f, ClientState.flashMaxTicks);
            int a = (int) (Mth.clamp(fp, 0f, 1f) * 115f);
            gg.fill(0, 0, width, height, (a << 24) | (ClientState.flashColor & 0x00FFFFFF));
        }

        // 2. Clean cinematic letterbox bars & title card during transformation cutscenes
        if (ClientState.isInCutscene()) {
            float p = 1.0f - (ClientState.cutsceneTicks - partialTick) / Math.max(1f, ClientState.cutsceneTotal);
            p = Mth.clamp(p, 0f, 1f);
            float ease = (p < 0.14f) ? (p / 0.14f) : (p > 0.86f ? ((1f - p) / 0.14f) : 1f);
            int barH = (int) (height * 0.085f * ease);
            if (barH > 0) {
                gg.fill(0, 0, width, barH, 0xE6080A0E);
                gg.fill(0, height - barH, width, height, 0xE6080A0E);
            }
            // Show clean centered title card right at & after climax pop
            if (p > 0.45f && p < 0.90f) {
                float ta = (p < 0.56f) ? ((p - 0.45f) / 0.11f) : (p > 0.80f ? ((0.90f - p) / 0.10f) : 1f);
                int alpha = Math.max(4, (int) (Mth.clamp(ta, 0f, 1f) * 245f));
                GearForm cf = ClientState.cutsceneForm;
                String title = cf.getTitleCard();
                int accent = cf.getPrimaryColor() & 0x00FFFFFF;
                int y = height - barH - 28;
                gg.drawCenteredString(font, title, width / 2, y, (alpha << 24) | 0xFFFFFF);
                int lineW = Math.min(180, font.width(title) + 24);
                gg.fill(width / 2 - lineW / 2, y + 12, width / 2 + lineW / 2, y + 13, (alpha << 24) | accent);
            }
            return;
        }

        if (!ClientState.localHasFruit) return;

        GearForm form = ClientState.localForm;
        int accent = form.getPrimaryColor() & 0x00FFFFFF;
        List<AbilityDef> abilities = AbilityRegistry.forForm(form);

        int marginX = 12;
        int slotW = 78;
        int slotH = 26;
        int gap = 4;
        int baseY = height - 14 - slotH;

        // Form label above ability strip
        String formLabel = form.getDisplayName() + (ClientState.localGigantTicks > 0
                ? String.format("  ·  Gigant %.1fs", ClientState.localGigantTicks / 20.0f) : "");
        String shiftHint = form == GearForm.BASE ? "[J] Transform" : "[J] Next  ·  [⇧J] Base";
        int headerY = baseY - 14;
        gg.drawString(font, formLabel, marginX, headerY, 0xFFF4F6FA, true);
        int hintX = marginX + font.width(formLabel) + 10;
        gg.drawString(font, shiftHint, hintX, headerY, 0xFFB0B8C5, true);
        gg.fill(marginX, baseY - 3, marginX + Math.min(260, abilities.size() * (slotW + gap) - gap), baseY - 2, 0xCC000000 | accent);

        // Compact single-row (or wrap if narrow screen) ability slots
        int perRow = Math.max(3, Math.min(abilities.size(), (width - marginX * 2) / (slotW + gap)));
        for (int i = 0; i < abilities.size(); i++) {
            AbilityDef def = abilities.get(i);
            int col = i % perRow;
            int row = i / perRow;
            int x = marginX + col * (slotW + gap);
            int y = baseY - row * (slotH + gap);

            int cd = ClientState.localCooldowns.getOrDefault(def.id(), 0);
            boolean ready = cd <= 0;

            gg.fill(x, y, x + slotW, y + slotH, ready ? 0xB80E1117 : 0xCC0B0D12);
            // Crisp hairline border
            int border = ready ? (0xAA000000 | accent) : 0x66404856;
            gg.fill(x, y, x + slotW, y + 1, border);
            gg.fill(x, y + slotH - 1, x + slotW, y + slotH, border);
            gg.fill(x, y, x + 1, y + slotH, border);
            gg.fill(x + slotW - 1, y, x + slotW, y + slotH, border);

            // Cooldown fill sweep
            if (!ready) {
                float frac = Mth.clamp(cd / (float) def.cooldownTicks(), 0f, 1f);
                int fillW = (int) (slotW * frac);
                gg.fill(x + 1, y + 1, x + Math.max(1, fillW), y + slotH - 1, 0x55000000 | accent);
            }

            // Key label + move name
            gg.drawString(font, def.shortKeyLabel(), x + 4, y + 4, ready ? (0xFF000000 | accent) : 0xFF7B8494, false);
            if (!ready) {
                String cds = String.format("%.1fs", cd / 20.0f);
                gg.drawString(font, cds, x + slotW - font.width(cds) - 4, y + 4, 0xFFE5E9F0, false);
            }
            String shortName = def.displayName().replace("Gum-Gum ", "");
            if (font.width(shortName) > slotW - 8) {
                shortName = font.plainSubstrByWidth(shortName, slotW - 10) + ".";
            }
            gg.drawString(font, shortName, x + 4, y + 15, ready ? 0xFFF2F4F8 : 0xFF8C95A6, false);
        }

        // Crisp 4-pip left-click combo chain indicator when actively chaining
        if (ClientState.localComboDisplayTicks > 0 && ClientState.localComboStep > 0) {
            int cx = width / 2;
            int cy = height / 2 + 18;
            int pipW = 10;
            int pipGap = 3;
            int totalW = ComboEngine.MAX_COMBO_STEPS * (pipW + pipGap) - pipGap;
            int sx = cx - totalW / 2;
            for (int s = 1; s <= ComboEngine.MAX_COMBO_STEPS; s++) {
                int px = sx + (s - 1) * (pipW + pipGap);
                boolean lit = s <= ClientState.localComboStep;
                gg.fill(px, cy, px + pipW, cy + 3, lit ? (0xFF000000 | accent) : 0x66303642);
            }
        }
    };

    private DevilFruitHud() {}
}
