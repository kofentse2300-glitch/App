package dev.saint.client;

import dev.saint.net.Net;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** The conversation box: gold-trimmed panel, typed text, numbered choices. */
public class DialogueScreen extends Screen {
    private Net.Dialogue d;
    private int shown;
    private int age;
    private CameraType before;
    private boolean answered;

    public DialogueScreen(Net.Dialogue d) {
        super(Component.literal("Dialogue"));
        this.d = d;
    }

    public int npcId() {
        return d.npc();
    }

    public void update(Net.Dialogue n) {
        d = n;
        shown = 0;
        answered = false;
    }

    @Override
    protected void init() {
        var mc = Minecraft.getInstance();
        if (before == null) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
    }

    @Override
    public void removed() {
        var mc = Minecraft.getInstance();
        if (before != null) mc.options.setCameraType(before);
        before = null;
        if (!answered || true) Net.CHANNEL.sendToServer(new Net.Choose(-1));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        age++;
        shown += 2;
    }

    private void choose(int i) {
        if (i < 0 || i >= d.choices().size() || answered) return;
        if (shown < d.text().length()) {
            shown = d.text().length();
            return;
        }
        answered = true;
        Net.CHANNEL.sendToServer(new Net.Choose(i));
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) {
            onClose();
            return true;
        }
        if (key == 257 || key == 32 || key == 335) {
            if (shown < d.text().length()) shown = d.text().length();
            else choose(0);
            return true;
        }
        if (key >= 49 && key <= 57) {
            choose(key - 49);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private int boxX() {
        return Math.max(12, width / 2 - 260);
    }

    private int boxW() {
        return Math.min(520, width - 24);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (shown < d.text().length()) {
            shown = d.text().length();
            return true;
        }
        int n = d.choices().size();
        int y0 = height - 120 - n * 20 - 6;
        for (int i = 0; i < n; i++) {
            int y = y0 + i * 20;
            if (mx >= boxX() + boxW() - 280 && mx <= boxX() + boxW() && my >= y && my <= y + 18) {
                choose(i);
                return true;
            }
        }
        if (n == 1) {
            choose(0);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int bx = boxX(), bw = boxW(), by = height - 114, bh = 100;
        // letterbox bars for the cinematic feel
        int bar = Math.min(26, (int) (age * 3.0));
        g.fill(0, 0, width, bar, 0xFF000000);
        g.fill(0, height - bar, width, height, 0xFF000000);
        // panel
        g.fill(bx, by, bx + bw, by + bh, 0xE60F1426);
        g.fill(bx + 3, by + 3, bx + bw - 3, by + bh - 3, 0x40FFFFFF & 0x20223355);
        frame(g, bx, by, bw, bh);
        // name plate
        String name = d.speaker();
        int nw = font.width(name) + 28;
        g.fill(bx + 14, by - 14, bx + 14 + nw, by + 6, 0xF01B2240);
        frame(g, bx + 14, by - 14, nw, 20);
        g.drawString(font, name, bx + 28, by - 8, 0xFFE9C46A, true);
        if (!d.subtitle().isEmpty()) g.drawString(font, d.subtitle(), bx + 28 + font.width(name) + 12, by - 8, 0xFF9AA5C8, false);
        // text
        String text = d.text().substring(0, Math.min(shown, d.text().length()));
        List<FormattedCharSequence> rows = font.split(Component.literal(text), bw - 36);
        int ty = by + 14;
        for (FormattedCharSequence r : rows) {
            g.drawString(font, r, bx + 18, ty, 0xFFF1ECDD, true);
            ty += 12;
        }
        boolean done = shown >= d.text().length();
        if (done) {
            int n = d.choices().size();
            int y0 = height - 120 - n * 20 - 6;
            for (int i = 0; i < n; i++) {
                int y = y0 + i * 20;
                int x = bx + bw - 280;
                boolean hover = mx >= x && mx <= bx + bw && my >= y && my <= y + 18;
                g.fill(x, y, bx + bw, y + 18, hover ? 0xF0343C66 : 0xE0141A30);
                frame(g, x, y, 280, 18);
                g.drawString(font, (i + 1) + "  " + d.choices().get(i), x + 8, y + 5, hover ? 0xFFFFE08A : 0xFFE9E4D0, true);
            }
        } else {
            g.drawString(font, "...", bx + bw - 24, by + bh - 16, 0xFF9AA5C8, false);
        }
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h) {
        int gold = 0xFFC9A44A, dark = 0xFF6B5524;
        g.fill(x, y, x + w, y + 1, gold);
        g.fill(x, y + h - 1, x + w, y + h, gold);
        g.fill(x, y, x + 1, y + h, gold);
        g.fill(x + w - 1, y, x + w, y + h, gold);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, dark);
        g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, dark);
        // corner studs
        g.fill(x - 1, y - 1, x + 3, y + 3, gold);
        g.fill(x + w - 3, y - 1, x + w + 1, y + 3, gold);
        g.fill(x - 1, y + h - 3, x + 3, y + h + 1, gold);
        g.fill(x + w - 3, y + h - 3, x + w + 1, y + h + 1, gold);
    }
}
