package dev.saint.client;

import dev.saint.net.Net;
import dev.saint.story.Quests;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** The quest journal (J). */
public class JournalScreen extends Screen {
    private int scroll;

    public JournalScreen() {
        super(Component.literal("Journal"));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, scroll - (int) (delta * 24));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int w = Math.min(420, width - 40), x = width / 2 - w / 2, y = 20, h = height - 40;
        g.fill(x, y, x + w, y + h, 0xF0120F1E);
        DialogueScreen.frame(g, x, y, w, h);
        g.drawCenteredString(font, "Journal of the Star-Walker", width / 2, y + 8, 0xFFE9C46A);
        g.enableScissor(x + 4, y + 24, x + w - 4, y + h - 4);
        int ty = y + 28 - scroll;
        for (int ch = 1; ch <= 7; ch++) {
            boolean any = false;
            for (Net.QLine l : ClientState.lines) if (l.chapter() == ch && !l.side()) any = true;
            if (!any) continue;
            g.drawString(font, Quests.CHAPTERS[ch], x + 12, ty, 0xFFC9A44A, true);
            ty += 14;
            for (Net.QLine l : ClientState.lines) {
                if (l.chapter() != ch) continue;
                boolean done = l.status() == 2;
                String mark = done ? "[x] " : "[ ] ";
                g.drawString(font, mark + (l.side() ? "(side) " : "") + l.title(), x + 18, ty, done ? 0xFF7C8AA8 : 0xFFFFFFFF, false);
                ty += 11;
                if (!done) {
                    List<FormattedCharSequence> rows = font.split(Component.literal(l.objective()), w - 50);
                    for (FormattedCharSequence r : rows) {
                        g.drawString(font, r, x + 30, ty, 0xFFB7C0DC, false);
                        ty += 10;
                    }
                }
                ty += 3;
            }
            ty += 6;
        }
        g.disableScissor();
    }
}
