package com.mythicfruits.client;

import com.mythicfruits.core.AbilityDef;
import com.mythicfruits.core.FormType;
import com.mythicfruits.core.FruitRules;
import com.mythicfruits.core.FruitType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class MythicHudOverlay implements IGuiOverlay {
    public static final MythicHudOverlay INSTANCE = new MythicHudOverlay();

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        FruitType fruit = ClientState.getFruit();
        if (fruit == FruitType.NONE) return;

        Font font = mc.font;
        FormType form = FruitRules.getFormByIndex(fruit, ClientState.getFormIndex());
        int accent = form != null ? form.getVfxColor() : fruit.getPrimaryColor();

        // Compact top-left Fruit & Form Crest
        int x = 12;
        int y = 12;
        g.fill(x, y, x + 168, y + 44, 0xA80D0F18);
        g.fill(x, y, x + 3, y + 44, 0xFF000000 | accent);
        g.drawString(font, fruit.getDisplayName(), x + 8, y + 6, 0xFFFFFF, true);
        if (form != null) {
            g.drawString(font, form.getDisplayName(), x + 8, y + 18, 0xFF000000 | accent, false);
        }

        // Stamina bar
        int barW = 152;
        float ratio = Math.max(0.0f, Math.min(1.0f, ClientState.getStamina() / 100.0f));
        g.fill(x + 8, y + 32, x + 8 + barW, y + 38, 0xCC1E2233);
        g.fill(x + 8, y + 32, x + 8 + (int) (barW * ratio), y + 38, 0xFF000000 | accent);

        // Bottom-left Ability slots (Z, X, C, V, R)
        AbilityDef[] abilities = AbilityDef.forFruit(fruit);
        int startY = height - 48;
        int slotX = 12;
        for (int i = 0; i < abilities.length; i++) {
            AbilityDef def = abilities[i];
            int cd = ClientState.getCooldown(i);
            float cdFrac = Math.min(1.0f, cd / (float) Math.max(1, def.cooldownTicks()));
            int boxW = 34;
            int boxH = 34;
            g.fill(slotX, startY, slotX + boxW, startY + boxH, 0xB80E111B);
            if (cd > 0) {
                int fillH = (int) (boxH * cdFrac);
                g.fill(slotX, startY + boxH - fillH, slotX + boxW, startY + boxH, 0xAAFF4466);
            } else {
                g.fill(slotX, startY + boxH - 2, slotX + boxW, startY + boxH, 0xFF000000 | accent);
            }
            g.drawCenteredString(font, def.keyLabel(), slotX + boxW / 2, startY + 7, cd > 0 ? 0xAAAAAA : 0xFFFFFF);
            String label = cd > 0 ? String.format("%.1f", cd / 20.0f) : "RDY";
            g.drawCenteredString(font, label, slotX + boxW / 2, startY + 20, cd > 0 ? 0xFFCC99 : (0xFF000000 | accent));
            slotX += boxW + 4;
        }

        // Transformation / Ultimate banner
        if (ClientState.getBannerTicks() > 0) {
            String text = ClientState.getBannerText();
            int tw = font.width(text);
            int bx = (width - tw) / 2;
            int by = Math.max(40, height / 4);
            g.fill(bx - 14, by - 6, bx + tw + 14, by + 16, 0xAA0A0C14);
            g.fill(bx - 14, by + 15, bx + tw + 14, by + 17, 0xFF000000 | ClientState.getBannerColor());
            g.drawString(font, text, bx, by + 1, 0xFFFFFF, true);
        }
    }
}
