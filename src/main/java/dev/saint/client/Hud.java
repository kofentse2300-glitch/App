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
        tracker(g, mc);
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
            ps.mulPose(Axis.ZP.rotationDegrees(rel + 180));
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
            int y = 66;
            g.drawCenteredString(font, t.title() + (t.sub().isEmpty() ? "" : ": " + t.sub()), width / 2, y, 0x00E9E4D0 | a);
        }
    }
}
