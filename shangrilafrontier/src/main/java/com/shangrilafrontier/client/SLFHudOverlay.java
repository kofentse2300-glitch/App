package com.shangrilafrontier.client;

import com.shangrilafrontier.core.SLFEffects;
import com.shangrilafrontier.core.SLFRegion;
import com.shangrilafrontier.core.SLFSkillTree;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

public final class SLFHudOverlay {
    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        SLFCutsceneEngine.renderOverlay(g, w, h);
        if (SLFCutsceneEngine.active) return;

        // Top-left SLF player status card (clean VRMMO slate-navy translucent frame)
        int px = 12, py = 12;
        g.fill(px, py, px + 188, py + 62, 0xB80B1420);
        g.fill(px, py, px + 188, py + 2, 0xFF4BE4FF);
        SLFRegion reg = SLFRegion.at(mc.player.getX(), mc.player.getZ());
        g.drawString(mc.font, "LV." + SLFClientState.level + "  " + reg.displayName, px + 8, py + 7, 0xFFEAF6FF, false);

        // HP bar
        float hpPct = Math.max(0f, Math.min(1f, mc.player.getHealth() / Math.max(1f, mc.player.getMaxHealth())));
        g.fill(px + 8, py + 20, px + 180, py + 27, 0xFF1A2533);
        g.fill(px + 8, py + 20, px + 8 + (int) (172 * hpPct), py + 27, 0xFF44D18E);

        // Vorpal Soul / XP bar
        float xpPct = Math.max(0f, Math.min(1f, (float) SLFClientState.xp / SLFSkillTree.xpForNextLevel(SLFClientState.level)));
        g.fill(px + 8, py + 31, px + 180, py + 36, 0xFF1A2533);
        g.fill(px + 8, py + 31, px + 8 + (int) (172 * xpPct), py + 36, 0xFF4BE4FF);

        // Togetsu Fusion Gauge
        float fusPct = Math.max(0f, Math.min(1f, SLFClientState.fusionGauge / 100f));
        g.fill(px + 8, py + 41, px + 180, py + 46, 0xFF1A2533);
        g.fill(px + 8, py + 41, px + 8 + (int) (172 * fusPct), py + 46, fusPct >= 1f ? 0xFFFFE169 : 0xFFB084FF);
        g.drawString(mc.font, "SP: " + SLFClientState.skillPoints + "   Fusion: " + (int) SLFClientState.fusionGauge + "%", px + 8, py + 50, 0xFFB8CCE0, false);

        // Lycagon Mark badge
        if (mc.player.hasEffect(SLFEffects.LYCAGON_MARK.get())) {
            g.fill(px, py + 66, px + 132, py + 82, 0xCC182438);
            g.drawString(mc.font, "\u00a7b\u2726 Lycagon's Mark", px + 6, py + 70, 0xFF5CE1FF, false);
        }

        // Top-right Quest Objective & Combo Counter
        String quest = switch (SLFClientState.storyStage) {
            case 0 -> "Speak with Emul in Firstia";
            case 1 -> "Defeat 3 Frontier Monsters (" + SLFClientState.kills + "/3)";
            case 2 -> "Visit Vysache & Challenge Lycagon";
            case 3 -> "Defeat Wezaemon the Tombguard";
            case 4 -> "Defeat Ctarnidd of the Abyss";
            default -> "Seven Colossi Legend Complete";
        };
        int qx = w - 210;
        g.fill(qx, 12, w - 12, 38, 0xA80B1420);
        g.fill(qx, 12, w - 12, 14, 0xFFFFC95C);
        g.drawString(mc.font, "\u00a7eUNIQUE SCENARIO", qx + 8, 17, 0xFFFFC95C, false);
        g.drawString(mc.font, quest, qx + 8, 27, 0xFFEAF6FF, false);

        if (SLFClientState.combo >= 2) {
            g.drawString(mc.font, "\u00a7b" + SLFClientState.combo + " HIT COMBO!", w - 128, 48, 0xFFFFFFFF, true);
        }

        // Compact key hints at bottom-left
        String camMode = SLFClientState.rpgCameraEnabled ? "RPG CAM" : "STD CAM";
        String mus = SLFClientState.musicEnabled ? "OST ON" : "OST OFF";
        g.drawString(mc.font, "[RMB] Weapon  [R] Dash  [G] Twin Moon  [Z] Parry  [C] Tempest  [K] Skills  [J] Story  [X] Lock  [F6] " + camMode + "  [M] " + mus, 12, h - 14, 0xB8DDEEFF, true);

        // Lock-on target indicator
        LivingEntity lt = SLFClientState.lockTarget;
        if (lt != null && lt.isAlive()) {
            g.fill(w / 2 - 70, 12, w / 2 + 70, 32, 0xBB0B1420);
            g.drawCenteredString(mc.font, "\u2316 " + lt.getName().getString() + " (" + (int) lt.getHealth() + " HP)", w / 2, 18, 0xFFFFE169);
        }
    }

    private SLFHudOverlay() {}
}
