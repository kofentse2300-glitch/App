package dev.saint.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.saint.net.Net;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Plays a cutscene: flies the camera along the script, draws bars, captions and the big title card. */
@Mod.EventBusSubscriber(modid = "saintfrontier", value = Dist.CLIENT)
public final class CutClient {
    private static Net.Cutscene cur;
    private static int t;
    private static float[] times;
    private static CameraType prev;
    private static boolean skipSent;
    /** last camera position the cutscene produced, for tests */
    public static Vec3 lastCam = Vec3.ZERO;

    private CutClient() {
    }

    public static boolean active() {
        return cur != null;
    }

    /** true while the camera is scripted and the player is locked */
    public static boolean frozen() {
        return cur != null && cur.style() == 0;
    }

    public static int time() {
        return t;
    }

    public static void start(Net.Cutscene c) {
        if (c.style() != 0 && frozen()) return;
        var mc = Minecraft.getInstance();
        if (c.style() == 0) {
            if (prev == null) prev = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            times = new float[c.keys().size()];
            float acc = 0;
            for (int i = 0; i < times.length; i++) {
                acc += c.keys().get(i).ticks();
                times[i] = acc;
            }
        }
        cur = c;
        t = 0;
        skipSent = false;
    }

    public static void stop() {
        if (cur == null) return;
        var mc = Minecraft.getInstance();
        if (cur.style() == 0 && prev != null) mc.options.setCameraType(prev);
        prev = null;
        cur = null;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || cur == null) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            stop();
            return;
        }
        t++;
        if (frozen() && t > 20 && !skipSent && mc.screen == null) {
            long w = mc.getWindow().getWindow();
            if (InputConstants.isKeyDown(w, 257) || InputConstants.isKeyDown(w, 335) || mc.options.keyJump.isDown()) {
                skipSent = true;
                Net.CHANNEL.sendToServer(new Net.CutSkip());
                stop();
                return;
            }
        }
        if (t > cur.total() + 6) stop();
    }

    @SubscribeEvent
    public static void out(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) {
        cur = null;
        prev = null;
    }

    // ---- camera ----

    private static Vec3 pos(int i) {
        var k = cur.keys().get(Mth.clamp(i, 0, cur.keys().size() - 1));
        return new Vec3(k.x(), k.y(), k.z());
    }

    private static Vec3 lookAt(int i) {
        var k = cur.keys().get(Mth.clamp(i, 0, cur.keys().size() - 1));
        return new Vec3(k.lx(), k.ly(), k.lz());
    }

    private static Vec3 spline(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double u) {
        double u2 = u * u, u3 = u2 * u;
        return a.scale(-u3 + 2 * u2 - u).add(b.scale(3 * u3 - 5 * u2 + 2)).add(c.scale(-3 * u3 + 4 * u2 + u)).add(d.scale(u3 - u2)).scale(0.5);
    }

    private static int seg;
    private static double segU;

    private static void locate(float now) {
        int n = times.length;
        if (n < 2) {
            seg = 0;
            segU = 0;
            return;
        }
        if (now >= times[n - 1]) {
            seg = n - 2;
            segU = 1;
            return;
        }
        int i = 0;
        while (i < n - 2 && now >= times[i + 1]) i++;
        seg = i;
        float span = times[i + 1] - times[i];
        segU = span <= 0 ? 1 : Mth.clamp((now - times[i]) / span, 0f, 1f);
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (!frozen() || times.length == 0) return;
        float now = t + (float) e.getPartialTick();
        locate(now);
        Vec3 at = spline(pos(seg - 1), pos(seg), pos(seg + 1), pos(seg + 2), segU);
        Vec3 look = spline(lookAt(seg - 1), lookAt(seg), lookAt(seg + 1), lookAt(seg + 2), segU);
        lastCam = at;
        ClientEvents.place(e.getCamera(), at);
        Vec3 d = look.subtract(at);
        e.setYaw((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90);
        e.setPitch((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
        e.setRoll(0);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        if (!frozen() || times.length == 0) return;
        locate(t + (float) e.getPartialTick());
        var a = cur.keys().get(Mth.clamp(seg, 0, cur.keys().size() - 1));
        var b = cur.keys().get(Mth.clamp(seg + 1, 0, cur.keys().size() - 1));
        e.setFOV(Mth.lerp((float) segU, a.fov(), b.fov()));
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        if (frozen()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void overlays(RenderGuiOverlayEvent.Pre e) {
        if (!frozen()) return;
        if (e.getOverlay().id().equals(VanillaGuiOverlay.CHAT_PANEL.id()) || e.getOverlay().id().getNamespace().equals("saintfrontier")) return;
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void blockInput(InputEvent.InteractionKeyMappingTriggered e) {
        if (frozen()) {
            e.setCanceled(true);
            e.setSwingHand(false);
        }
    }

    // ---- drawing (called from Hud) ----

    /** returns true if the normal HUD should be hidden */
    static boolean draw(GuiGraphics g, int w, int h) {
        if (cur == null) return false;
        var mc = Minecraft.getInstance();
        var font = mc.font;
        int total = cur.total();
        if (cur.style() == 0) {
            float in = Mth.clamp(t / 14f, 0, 1), out = Mth.clamp((total - t) / 14f, 0, 1);
            float bar = Math.min(in, out);
            int bh = (int) (h * 0.115f * bar);
            g.fill(0, 0, w, bh, 0xFF000000);
            g.fill(0, h - bh, w, h, 0xFF000000);
            g.fill(0, bh, w, bh + 1, 0xFFC9A44A);
            g.fill(0, h - bh - 1, w, h - bh, 0xFFC9A44A);
            for (Net.Cap c : cur.caps()) {
                if (t < c.from() || t > c.from() + c.dur()) continue;
                float a = Mth.clamp(Math.min(t - c.from(), c.from() + c.dur() - t) / 8f, 0, 1);
                if (a < 0.04f) continue;
                int al = ((int) (a * 255) << 24);
                List<FormattedCharSequence> rows = font.split(Component.literal(c.text()), Math.min(w - 60, 420));
                int y = h - bh - 12 - rows.size() * 11;
                for (FormattedCharSequence r : rows) {
                    int rw = font.width(r);
                    g.drawString(font, r, (w - rw) / 2, y, (al | 0x00F3E6C4), true);
                    y += 11;
                }
            }
            if (t > 20) g.drawString(font, "Enter / Jump: skip", w - font.width("Enter / Jump: skip") - 8, h - 12, ((int) (0.55f * 255) << 24) | 0xC8D0E8, false);
        }
        boolean shown = title(g, w, h);
        return cur != null && (cur.style() == 0 || shown);
    }

    private static boolean title(GuiGraphics g, int w, int h) {
        if (cur.title().isEmpty() || t < cur.titleAt() || t > cur.titleAt() + cur.titleDur()) return false;
        var font = Minecraft.getInstance().font;
        int local = t - cur.titleAt();
        float a = Mth.clamp(Math.min(local, cur.titleDur() - local) / 14f, 0, 1);
        if (a < 0.04f) return true;
        int al = (int) (a * 255) << 24;
        int cy = cur.style() == 0 ? h / 2 - 20 : h / 4;
        int line = (int) (Math.min(w * 0.36f, 150f + font.width(cur.title()) * 1.2f) * Mth.clamp(local / 18f, 0, 1));
        g.fill(w / 2 - line, cy + 20, w / 2 + line, cy + 21, al | 0xC9A44A);
        var ps = g.pose();
        ps.pushPose();
        ps.translate(w / 2f, cy, 0);
        float s = 2.8f;
        ps.scale(s, s, 1);
        g.drawString(font, cur.title(), -font.width(cur.title()) / 2, -4, al | 0xF6E7B0, true);
        ps.popPose();
        if (!cur.sub().isEmpty()) g.drawString(font, cur.sub(), (w - font.width(cur.sub())) / 2, cy + 27, al | 0xD7DCF0, true);
        // little diamonds at the ends of the rule
        g.fill(w / 2 - line - 2, cy + 19, w / 2 - line + 2, cy + 23, al | 0xC9A44A);
        g.fill(w / 2 + line - 2, cy + 19, w / 2 + line + 2, cy + 23, al | 0xC9A44A);
        return true;
    }
}
