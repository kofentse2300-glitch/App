package com.grandlinefruits.client;

import com.grandlinefruits.ability.AbilitySlot;
import com.grandlinefruits.ability.ComboDefinition;
import com.grandlinefruits.ability.DevilFruitAbility;
import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.capability.DevilFruitData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

public class RubberHudOverlay implements IGuiOverlay {
    private static final AbilitySlot[] BASE_SLOTS = {
            AbilitySlot.R, AbilitySlot.G, AbilitySlot.Z, AbilitySlot.C, AbilitySlot.X
    };

    @Override
    public void render(ForgeGui gui, GuiGraphics gg, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        // Clean anime letterbox cinema bars & Gear Title card during transformation cutscene
        if (CinematicsManager.isInCutscene()) {
            float p = CinematicsManager.getCutsceneProgress(partialTick);
            float barAlpha = (float) Math.sin(p * Math.PI);
            int barH = (int) (screenHeight * 0.13f * Math.min(1.0f, barAlpha * 1.4f));
            gg.fill(0, 0, screenWidth, barH, 0xEE08080C);
            gg.fill(0, screenHeight - barH, screenWidth, screenHeight, 0xEE08080C);

            GearForm cf = CinematicsManager.getCutsceneForm();
            String banner = cf.getDisplayName().toUpperCase();
            int tw = mc.font.width(banner);
            gg.drawString(mc.font, banner, (screenWidth - tw) / 2, screenHeight - barH + 10,
                    0xFF000000 | cf.getPrimaryColor(), true);
            return;
        }

        DevilFruitData data = ClientFruitState.get();
        if (!data.hasGumGumFruit()) return;

        GearForm form = data.getCurrentForm();
        long now = System.currentTimeMillis();
        int panelX = 12;
        int panelY = screenHeight - 96;

        // Compact Gear badge + combo indicator
        int accent = 0xFF000000 | form.getPrimaryColor();
        gg.fill(panelX, panelY, panelX + 188, panelY + 84, 0xAA0C0D12);
        gg.fill(panelX, panelY, panelX + 3, panelY + 84, accent);
        gg.drawString(mc.font, form.getDisplayName() + "  [J]", panelX + 8, panelY + 6, accent, true);

        int step = data.getComboStep();
        gg.drawString(mc.font, "LMB Combo: " + (step + 1) + "/4  (0.3s)", panelX + 8, panelY + 18, 0xFFD9D9E2, false);

        // Ability slots R, G, Z, C, X
        List<DevilFruitAbility> formAbilities = DevilFruitAbility.forForm(form);
        boolean shift = mc.player.isShiftKeyDown();
        int rowY = panelY + 32;
        for (int i = 0; i < BASE_SLOTS.length; i++) {
            AbilitySlot slot = BASE_SLOTS[i];
            DevilFruitAbility ab = DevilFruitAbility.resolve(form, slot, shift);
            if (ab == null) continue;
            int bx = panelX + 8 + i * 35;
            long rem = data.getRemainingCooldownMs(ab, now);
            float frac = rem > 0 ? Math.min(1.0f, (float) rem / (float) ab.getCooldownMs()) : 0f;

            gg.fill(bx, rowY, bx + 32, rowY + 34, 0xCC181B24);
            if (frac > 0f) {
                int fillH = (int) (34 * frac);
                gg.fill(bx, rowY + (34 - fillH), bx + 32, rowY + 34, 0x88FF4455);
            } else {
                gg.fill(bx, rowY, bx + 32, rowY + 2, accent);
            }
            gg.drawString(mc.font, slot.getLabel(), bx + 11, rowY + 6, 0xFFFFFFFF, true);
            String shortName = ab.getDisplayName().length() > 5 ? ab.getDisplayName().substring(0, 5) : ab.getDisplayName();
            gg.drawString(mc.font, shortName, bx + 2, rowY + 20, 0xFFBBBBCC, false);
        }

        // Hint if Shift unlocks King Kong Gun or Bajrang Gun
        if (form == GearForm.GEAR_4_BOUNCE || form == GearForm.GEAR_4_SNAKE) {
            gg.drawString(mc.font, "Shift+R: King Kong Gun", panelX + 8, panelY + 71, 0xFFFFD166, false);
        } else if (form == GearForm.GEAR_5) {
            gg.drawString(mc.font, "Shift+X: Bajrang Gun", panelX + 8, panelY + 71, 0xFFFFD166, false);
        } else {
            gg.drawString(mc.font, "Shift+J: Base Form", panelX + 8, panelY + 71, 0xFF9EA4B0, false);
        }
    }
}
