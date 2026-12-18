package dev.saint.client;

import com.mojang.math.Axis;
import dev.saint.net.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/** Fantasy HUD pieces: the quest tracker with a compass arrow, and the banners. */
final class Hud {
    private Hud() {
    }

    static void draw(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof DialogueScreen) return;
        if (CutClient.draw(g, width, height)) return;
        tracker(g, mc);
        Minimap.draw(g, mc, width, height);
        abilityPanel(g, mc, width, height);
        banner(g, mc, width, height);
    }

    private static void tracker(GuiGraphics g, Minecraft mc) {
        Net.QLine l = ClientState.trackedLine();
        if (l == null) return;
        var font = mc.font;
        int x = 10, y = 10, w = 196;
        List<FormattedCharSequence> rows = font.split(Component.literal(l.objective()), w - 20);
        int h = 36 + rows.size() * 10 + (l.target() ? 14 : 0);
        g.fill(x, y, x + w, y + h, 0xB00F1426);
        DialogueScreen.frame(g, x, y, w, h);
        String chap = l.chapter() >= 1 && l.chapter() <= 7 ? dev.saint.story.Quests.CHAPTERS[l.chapter()] : "";
        g.drawString(font, chap, x + 8, y + 7, 0xFFC9A44A, false);
        g.drawString(font, l.title(), x + 8, y + 18, 0xFFFFFFFF, true);
        int ty = y + 31;
        for (FormattedCharSequence r : rows) {
            g.drawString(font, r, x + 8, ty, 0xFFC8D0E8, false);
            ty += 10;
        }
        if (l.target()) {
            double dx = l.x() - mc.player.getX(), dz = l.z() - mc.player.getZ();
            int dist = (int) Math.sqrt(dx * dx + dz * dz);
            float want = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
            float rel = Mth.wrapDegrees(want - mc.player.getYRot());
            g.drawString(font, dist + " m", x + 24, ty + 3, 0xFFE9C46A, true);
            var ps = g.pose();
            ps.pushPose();
            ps.translate(x + 13, ty + 7, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(rel));
            for (int i = 0; i < 5; i++) g.fill(-i, i - 4, i + 1, i - 3, 0xFFE9C46A);
            g.fill(-1, 1, 2, 5, 0xFFE9C46A);
            ps.popPose();
        }
    }

    private static void banner(GuiGraphics g, Minecraft mc, int width, int height) {
        Net.Toast t = ClientState.showing;
        if (t == null) return;
        var font = mc.font;
        float k = ClientState.showTick / (float) ClientState.TOAST_TIME;
        float fade = Mth.clamp(Math.min(k * 8, (1 - k) * 8), 0, 1);
        int a = (int) (fade * 255) << 24;
        if (a == 0) return;
        var ps = g.pose();
        if (t.kind() == 1) {
            // place title
            int y = height / 4;
            ps.pushPose();
            ps.translate(width / 2f, y, 0);
            ps.scale(2.6f, 2.6f, 1);
            g.drawCenteredString(font, t.title(), 0, 0, 0x00E9C46A | a);
            ps.popPose();
            int lw = font.width(t.title()) * 26 / 10;
            g.fill(width / 2 - lw / 2, y + 28, width / 2 + lw / 2, y + 29, 0xC9A44A | a);
            g.drawCenteredString(font, t.sub(), width / 2, y + 36, 0x00D6DCF0 | a);
        } else if (t.kind() == 0) {
            int y = 34;
            int w = Math.max(font.width(t.title()), font.width(t.sub())) + 60;
            g.fill(width / 2 - w / 2, y - 6, width / 2 + w / 2, y + 34, (int) (fade * 0xB0) << 24 | 0x0F1426);
            g.drawCenteredString(font, t.sub(), width / 2, y, 0x00C9A44A | a);
            ps.pushPose();
            ps.translate(width / 2f, y + 12, 0);
            ps.scale(1.5f, 1.5f, 1);
            g.drawCenteredString(font, t.title(), 0, 0, 0x00FFFFFF | a);
            ps.popPose();
        } else {
            String line = t.title() + (t.sub().isEmpty() ? "" : ": " + t.sub());
            int y = height - 70;
            int lw = Math.min(width - 40, font.width(line) + 24);
            g.fill(width / 2 - lw / 2, y - 5, width / 2 + lw / 2, y + 15, (int) (fade * 0x99) << 24 | 0x0F1426);
            g.drawCenteredString(font, font.plainSubstrByWidth(line, width - 60), width / 2, y + 1, 0x00E9E4D0 | a);
        }
    }

    // ---- abilities on the right side ----

    private record Row(String key, String name, int cd, int max, boolean on) {
    }

    private static void abilityPanel(GuiGraphics g, Minecraft mc, int width, int height) {
        var font = mc.font;
        String formName = ClientCombat.form == 0 ? "Human" : dev.saint.combat.Combat.FORM_NAMES[ClientCombat.form];
        boolean b = ClientCombat.blade;
        Row[] rows = {
                new Row("LMB", "Star Slash " + (ClientCombat.combo > 0 ? "  " + "\u25CF".repeat(ClientCombat.combo) : ""), 0, 1, b),
                new Row(ClientCombat.RUSH.getTranslatedKeyMessage().getString(), "Comet Rush", ClientCombat.cd[0], 120, b),
                new Row(ClientCombat.STARFALL.getTranslatedKeyMessage().getString(), "Starfall Burst", ClientCombat.cd[1], 200, b),
                new Row(ClientCombat.VOLLEY.getTranslatedKeyMessage().getString(), "Crescent Volley", ClientCombat.cd[2], 160, b),
                new Row("RMB", "Diamond Spires", ClientCombat.cd[3], 500, b),
                new Row(ClientCombat.FORM.getTranslatedKeyMessage().getString(), "Form: " + formName, ClientCombat.formCd, 400, ClientCombat.unlocked != 0),
                new Row("SHIFT", "Dash", ClientCombat.cd[4], 12, true),
        };
        int w = 132, rh = 19;
        int x = width - w - 8;
        int y = Math.max(height / 2 - (rows.length * rh) / 2 - 10, Minimap.bottom(height) + 6);
        g.fill(x - 4, y - 5, x + w + 4, y + rows.length * rh + 3, 0x9A0F1426);
        DialogueScreen.frame(g, x - 4, y - 5, w + 8, rows.length * rh + 8);
        for (int i = 0; i < rows.length; i++) {
            Row r = rows[i];
            int ry = y + i * rh;
            int col = r.on ? 0xFFFFFFFF : 0xFF7A8099;
            int kw = Math.max(26, font.width(r.key) + 8);
            g.fill(x, ry, x + kw, ry + 15, 0xFF232B4A);
            g.renderOutline(x, ry, kw, 15, r.cd > 0 ? 0xFF6A5A30 : 0xFFC9A44A);
            g.drawCenteredString(font, r.key, x + kw / 2, ry + 4, r.cd > 0 ? 0xFF9A8F70 : 0xFFE9C46A);
            g.drawString(font, r.name, x + kw + 5, ry + 4, col, true);
            if (r.cd > 0 && r.max > 1) {
                int bw = (int) ((w - kw - 5) * Mth.clamp(r.cd / (float) r.max, 0, 1));
                g.fill(x + kw + 5, ry + 14, x + kw + 5 + bw, ry + 15, 0xFFC95A3A);
            }
        }
        int ty = y + rows.length * rh + 8;
        if (ClientCombat.formLeft > 0) {
            int bw = (int) (w * Mth.clamp(ClientCombat.formLeft / 2400f, 0, 1));
            g.fill(x, ty, x + w, ty + 4, 0x90000000);
            g.fill(x, ty, x + bw, ty + 4, ClientCombat.form == 1 ? 0xFFE0482A : ClientCombat.form == 2 ? 0xFF2AC8D8 : 0xFFE8B02A);
            ty += 8;
        }
        if (ClientCombat.chain >= 2) {
            String c = "x" + ClientCombat.chain + " CHAIN";
            g.drawString(font, c, x + w - font.width(c), ty, 0xFFE9C46A, true);
        }
        // stamina, only while it is being used
        if (ClientCombat.stamina < 99.5f) {
            int cx = width / 2, cy = height / 2 + 22, sw = 44;
            float k = ClientCombat.stamina / 100f;
            g.fill(cx - sw / 2 - 1, cy - 1, cx + sw / 2 + 1, cy + 4, 0xA0000000);
            int col = ClientCombat.exhausted || k < 0.25f ? 0xFFE0482A : 0xFF8AE04A;
            g.fill(cx - sw / 2, cy, cx - sw / 2 + (int) (sw * k), cy + 3, col);
        }
    }
}
