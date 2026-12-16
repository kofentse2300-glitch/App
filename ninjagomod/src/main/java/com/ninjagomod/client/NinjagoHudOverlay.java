package com.ninjagomod.client;

import com.ninjagomod.config.NinjagoConfig;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.item.GoldenWeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class NinjagoHudOverlay {

    public static final IGuiOverlay OVERLAY = (gui, gfx, partialTick, screenW, screenH) -> {
        if (!NinjagoConfig.CLIENT.enableHud.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (mc.screen != null) return;

        PlayerNinjagoData data = ClientPacketHandler.getLocalData();
        NinjagoElement elem = data.getActiveElement();
        int accent = elem.getPrimaryColor();
        int secondary = elem.getSecondaryColor();

        float scale = NinjagoConfig.CLIENT.hudScale.get().floatValue();
        gfx.pose().pushPose();
        gfx.pose().scale(scale, scale, 1.0F);
        int sw = Math.round(screenW / scale);
        int sh = Math.round(screenH / scale);

        // Top-right Quest Banner & Mastery Summary
        if (NinjagoConfig.CLIENT.showQuestBanner.get()) {
            int bw = 186;
            int bh = 38;
            int bx = sw - bw - 8;
            int by = 8;
            gfx.fill(bx, by, bx + bw, by + bh, 0xB8090D16);
            gfx.fill(bx, by, bx + bw, by + 2, accent);
            gfx.fill(bx, by + bh - 1, bx + bw, by + bh, 0xFF78350F);

            String header = elem.getDisplayName() + "  |  MP: " + data.getMasteryPoints();
            if (data.isFourArmsActive()) header += "  [4-ARMS]";
            gfx.drawString(mc.font, header, bx + 6, by + 5, accent, true);
            String questTitle = data.getQuestStage().getTitle();
            if (questTitle.length() > 30) questTitle = questTitle.substring(0, 29) + "...";
            gfx.drawString(mc.font, questTitle, bx + 6, by + 16, 0xFFE2E8F0, false);

            // Mastery XP thin progress bar
            int xpW = Math.round((bw - 12) * (Math.min(100, data.getMasteryXp()) / 100.0F));
            gfx.fill(bx + 6, by + 30, bx + bw - 6, by + 33, 0xFF1E293B);
            gfx.fill(bx + 6, by + 30, bx + 6 + xpW, by + 33, secondary);
        }

        // Right-Side Ninjago Abilities Dock: [R], [Z], [G], [C] + [RMB] Weapon
        int slotW = 104;
        int slotH = 22;
        int gap = 4;
        int totalH = 5 * slotH + 4 * gap;
        int startX = sw - slotW - 8;
        int startY = (sh - totalH) / 2;

        drawAbilitySlot(gfx, mc, startX, startY, slotW, slotH, "R",
                getLabelR(elem), data.getCdR(), NinjagoConfig.SERVER.cooldownR.get(), accent);
        drawAbilitySlot(gfx, mc, startX, startY + (slotH + gap), slotW, slotH, "Z",
                getLabelZ(elem), data.getCdZ(), NinjagoConfig.SERVER.cooldownZ.get(), accent);
        drawAbilitySlot(gfx, mc, startX, startY + 2 * (slotH + gap), slotW, slotH, "G",
                getLabelG(elem), data.getCdG(), NinjagoConfig.SERVER.cooldownG.get(), accent);
        drawAbilitySlot(gfx, mc, startX, startY + 3 * (slotH + gap), slotW, slotH, "C",
                "Spinjitzu", data.getCdC(), NinjagoConfig.SERVER.cooldownSpinjitzu.get(), accent);

        boolean holdingWeapon = mc.player.getMainHandItem().getItem() instanceof GoldenWeaponItem;
        String weaponSkill = data.isFourArmsActive() ? "Quad Barrage" : (holdingWeapon ? "Weapon Art" : "No Weapon");
        drawAbilitySlot(gfx, mc, startX, startY + 4 * (slotH + gap), slotW, slotH, "RMB",
                weaponSkill, data.getCdWeapon(), NinjagoConfig.SERVER.cooldownWeapon.get(),
                holdingWeapon ? 0xFFFACC15 : 0xFF64748B);

        // Compact [K] Book hint below dock
        gfx.drawString(mc.font, "[K] Tome of Spinjitzu", startX + 2, startY + totalH + 5, 0xFFCBD5E1, true);

        gfx.pose().popPose();
    };

    private static void drawAbilitySlot(GuiGraphics gfx, Minecraft mc, int x, int y, int w, int h,
                                        String key, String label, int cd, int maxCd, int accent) {
        boolean ready = cd <= 0;
        int bg = ready ? 0xC4111827 : 0xAA0F172A;
        gfx.fill(x, y, x + w, y + h, bg);

        // Gold/element left border & top trim
        int border = ready ? accent : 0xFF475569;
        gfx.fill(x, y, x + 3, y + h, border);
        gfx.fill(x, y, x + w, y + 1, ready ? 0x88FACC15 : 0x44475569);

        // Key badge on right side
        int badgeW = key.length() > 1 ? 24 : 16;
        int badgeX = x + w - badgeW - 4;
        int badgeY = y + 4;
        gfx.fill(badgeX, badgeY, badgeX + badgeW, badgeY + 14, ready ? border : 0xFF334155);
        gfx.drawCenteredString(mc.font, key, badgeX + badgeW / 2, badgeY + 3, ready ? 0xFF090D16 : 0xFF94A3B8);

        // Ability name or cooldown timer
        String text = ready ? label : String.format("%.1fs", cd / 20.0F);
        gfx.drawString(mc.font, text, x + 7, y + 7, ready ? 0xFFF8FAFC : 0xFF94A3B8, false);

        // Cooldown fill bar along bottom
        if (!ready && maxCd > 0) {
            float frac = Math.min(1.0F, cd / (float) maxCd);
            int barW = Math.round((w - 3) * frac);
            gfx.fill(x + 3, y + h - 2, x + 3 + barW, y + h, accent);
        }
    }

    private static String getLabelR(NinjagoElement el) {
        return switch (el) {
            case FIRE -> "Flame Blast";
            case LIGHTNING -> "Storm Bolt";
            case EARTH -> "Quake Spike";
            case ICE -> "Frost Lance";
            case GOLDEN -> "Gold Beam";
            default -> "Elem Blast";
        };
    }

    private static String getLabelZ(NinjagoElement el) {
        return switch (el) {
            case FIRE -> "Flame Dash";
            case LIGHTNING -> "Flash Step";
            case EARTH -> "Tremor Leap";
            case ICE -> "Ice Slide";
            case GOLDEN -> "Airjitzu";
            default -> "Mobility";
        };
    }

    private static String getLabelG(NinjagoElement el) {
        return switch (el) {
            case FIRE -> "Inferno Nova";
            case LIGHTNING -> "Skyfall";
            case EARTH -> "Meteor Slam";
            case ICE -> "Blizzard";
            case GOLDEN -> "Convergence";
            default -> "Ultimate";
        };
    }

    private NinjagoHudOverlay() {}
}
