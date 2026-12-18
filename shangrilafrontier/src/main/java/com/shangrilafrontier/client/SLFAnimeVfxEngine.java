package com.shangrilafrontier.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.core.SLFRegion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Pure GPU-rendered anime VFX engine — ZERO vanilla Minecraft particles used.
 * Renders multi-layered crescent slash arcs, crit starbursts, expanding shockwave rings,
 * dash afterimages, rotating geometric magic circles, jagged Clear Sky lightning bolts,
 * ambient drifting sakura petals / spirit wisps, and screen-space manga speed lines.
 */
@Mod.EventBusSubscriber(modid = ShangriLaFrontierMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SLFAnimeVfxEngine {

    public enum VfxType {
        SLASH_ARC,       // dual-layer anime crescent slash (white core + neon rim)
        STARBURST,       // 8-point crit impact flash
        SHOCKWAVE_RING,  // expanding horizontal torus ring
        MAGIC_CIRCLE,    // rotating arcane hexagram rune ring
        LIGHTNING_BOLT,  // jagged vertical anime lightning strike
        AFTERIMAGE       // phantom dash ghost silhouette
    }

    public static final class AnimeEffect {
        public final VfxType type;
        public final double x, y, z;
        public final float yaw, pitch, scale;
        public final int color;
        public int age = 0;
        public final int maxAge;

        public AnimeEffect(VfxType type, double x, double y, double z,
                           float yaw, float pitch, int color, float scale, int maxAge) {
            this.type = type;
            this.x = x; this.y = y; this.z = z;
            this.yaw = yaw; this.pitch = pitch;
            this.color = color; this.scale = scale; this.maxAge = maxAge;
        }
    }

    private static final class FloatingPetal {
        double x, y, z;
        float phase, speed, size;
        int color;
    }

    public static final List<AnimeEffect> EFFECTS = new ArrayList<>();
    private static final List<FloatingPetal> PETALS = new ArrayList<>();
    public static float speedLinesIntensity = 0f;
    public static float flashAlpha = 0f;
    public static int flashColor = 0xFFFFFFFF;
    private static boolean petalsInit = false;

    public static void spawn(VfxType type, double x, double y, double z,
                             float yaw, float pitch, int color, float scale, int maxAge) {
        if (EFFECTS.size() > 80) EFFECTS.remove(0);
        EFFECTS.add(new AnimeEffect(type, x, y, z, yaw, pitch, color, scale, maxAge));
    }

    public static void triggerImpactFlash(int color, float strength, float speedLines) {
        flashColor = color;
        flashAlpha = Math.max(flashAlpha, strength);
        speedLinesIntensity = Math.max(speedLinesIntensity, speedLines);
    }

    public static void spawnSlashBurst(double x, double y, double z, float yaw, int color, float scale) {
        spawn(VfxType.SLASH_ARC, x, y, z, yaw, (float) ((Math.random() - 0.5) * 0.7), color, scale, 16);
        spawn(VfxType.STARBURST, x, y, z, yaw, 0f, color, scale * 0.9f, 12);
        if (scale >= 1.4f) {
            spawn(VfxType.SHOCKWAVE_RING, x, y - 0.4, z, 0f, 0f, color, scale * 1.1f, 20);
            triggerImpactFlash(color, 0.22f, 0.85f);
        }
    }

    public static void spawnDashTrail(double x, double y, double z, float yaw, int color) {
        spawn(VfxType.AFTERIMAGE, x, y, z, yaw, 0f, color, 1.0f, 14);
        spawn(VfxType.SHOCKWAVE_RING, x, y + 0.15, z, 0f, 0f, color, 0.9f, 16);
        speedLinesIntensity = Math.max(speedLinesIntensity, 0.95f);
    }

    public static void spawnLightningStrike(double x, double y, double z, int color) {
        spawn(VfxType.LIGHTNING_BOLT, x, y, z, (float) (Math.random() * 6.28), 0f, color, 1.0f, 14);
        spawn(VfxType.SHOCKWAVE_RING, x, y + 0.1, z, 0f, 0f, color, 1.6f, 22);
        spawn(VfxType.STARBURST, x, y + 0.6, z, 0f, 0f, color, 1.3f, 12);
        triggerImpactFlash(color, 0.30f, 0.7f);
    }

    public static void spawnMagicCircle(double x, double y, double z, int color, float scale, int duration) {
        spawn(VfxType.MAGIC_CIRCLE, x, y + 0.08, z, 0f, 0f, color, scale, duration);
    }

    public static void tick() {
        speedLinesIntensity *= 0.86f;
        flashAlpha *= 0.74f;
        Iterator<AnimeEffect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            AnimeEffect e = it.next();
            e.age++;
            if (e.age >= e.maxAge) it.remove();
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        if (!petalsInit) {
            petalsInit = true;
            PETALS.clear();
            for (int i = 0; i < 42; i++) {
                FloatingPetal fp = new FloatingPetal();
                fp.x = px + (Math.random() - 0.5) * 44;
                fp.y = py + Math.random() * 14 - 2;
                fp.z = pz + (Math.random() - 0.5) * 44;
                fp.phase = (float) (Math.random() * Math.PI * 2);
                fp.speed = 0.025f + (float) Math.random() * 0.04f;
                fp.size = 0.09f + (float) Math.random() * 0.09f;
                fp.color = (i % 3 == 0) ? 0xFFFFD8E8 : (i % 3 == 1 ? 0xFFF7A8C4 : 0xFF9CEEFF);
                PETALS.add(fp);
            }
        }
        SLFRegion reg = SLFRegion.at(px, pz);
        for (FloatingPetal fp : PETALS) {
            fp.phase += 0.06f;
            fp.y -= fp.speed;
            fp.x += Math.sin(fp.phase) * 0.03 + 0.015;
            fp.z += Math.cos(fp.phase * 0.8) * 0.025;
            if (fp.y < py - 3 || Math.hypot(fp.x - px, fp.z - pz) > 26) {
                fp.x = px + (Math.random() - 0.5) * 38;
                fp.y = py + 8 + Math.random() * 10;
                fp.z = pz + (Math.random() - 0.5) * 38;
                fp.color = switch (reg) {
                    case FIRSTIA, RABITUZA -> (Math.random() < 0.72) ? 0xFFFFC4DA : 0xFF9EF4FF;
                    case RAMPANT_FOREST -> (Math.random() < 0.65) ? 0xFFAEE87E : 0xFFFFFFCC;
                    case SECONDIL_MARSH -> (Math.random() < 0.7) ? 0xFF90D8B4 : 0xFF7FA898;
                    case WORLDS_GRAVEYARD -> (Math.random() < 0.65) ? 0xFF8CD8FF : 0xFFBFA8FF;
                    default -> 0xFFFFE6A8;
                };
            }
        }
    }

    public static void clear() {
        EFFECTS.clear();
        PETALS.clear();
        petalsInit = false;
        speedLinesIntensity = 0f;
        flashAlpha = 0f;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        float pt = event.getPartialTick();

        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // 1. Drifting anime sakura petals / spirit wisps
        for (FloatingPetal fp : PETALS) {
            float sx = (float) fp.x;
            float sy = (float) fp.y;
            float sz = (float) fp.z;
            float s = fp.size;
            float ca = (float) Math.cos(fp.phase) * s;
            float sa = (float) Math.sin(fp.phase) * s;
            int r = (fp.color >> 16) & 255;
            int g = (fp.color >> 8) & 255;
            int b = fp.color & 255;
            SLFMeshLib.quadColor(buf, m,
                sx - ca, sy - s * 0.4f, sz - sa,
                sx + sa, sy + s * 0.7f, sz - ca,
                sx + ca, sy + s * 0.4f, sz + sa,
                sx - sa, sy - s * 0.7f, sz + ca,
                r, g, b, 215);
        }

        // 2. Active anime combat VFX
        for (AnimeEffect e : EFFECTS) {
            float p = Math.min(1f, (e.age + pt) / Math.max(1, e.maxAge));
            float fade = 1f - p * p;
            int cr = (e.color >> 16) & 255;
            int cg = (e.color >> 8) & 255;
            int cb = e.color & 255;
            float ex = (float) e.x, ey = (float) e.y, ez = (float) e.z;

            switch (e.type) {
                case SLASH_ARC -> {
                    float rad = (1.1f + p * 2.4f) * e.scale;
                    int segs = 18;
                    float cosP = (float) Math.cos(e.pitch);
                    float sinP = (float) Math.sin(e.pitch);
                    for (int i = 0; i < segs; i++) {
                        float t0 = (float) i / segs;
                        float t1 = (float) (i + 1) / segs;
                        float a0 = e.yaw - 1.35f + 2.7f * t0;
                        float a1 = e.yaw - 1.35f + 2.7f * t1;
                        float w0 = (float) Math.sin(t0 * Math.PI) * 0.62f * e.scale * (1f - p * 0.35f);
                        float w1 = (float) Math.sin(t1 * Math.PI) * 0.62f * e.scale * (1f - p * 0.35f);
                        float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                        float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                        float iy0 = sinP * (t0 - 0.5f) * 1.4f * e.scale;
                        float iy1 = sinP * (t1 - 0.5f) * 1.4f * e.scale;
                        // Outer colored aura ribbon
                        SLFMeshLib.quadColor(buf, m,
                            ex + c0 * rad, ey + iy0, ez + s0 * rad,
                            ex + c0 * (rad + w0 * cosP), ey + iy0 + w0 * 0.25f, ez + s0 * (rad + w0 * cosP),
                            ex + c1 * (rad + w1 * cosP), ey + iy1 + w1 * 0.25f, ez + s1 * (rad + w1 * cosP),
                            ex + c1 * rad, ey + iy1, ez + s1 * rad,
                            cr, cg, cb, (int) (210 * fade));
                        // Razor-sharp bright white anime inner core
                        float cw0 = w0 * 0.38f, cw1 = w1 * 0.38f;
                        SLFMeshLib.quadColor(buf, m,
                            ex + c0 * (rad + cw0 * 0.5f), ey + iy0 + 0.04f, ez + s0 * (rad + cw0 * 0.5f),
                            ex + c0 * (rad + cw0 * 1.6f), ey + iy0 + 0.09f, ez + s0 * (rad + cw0 * 1.6f),
                            ex + c1 * (rad + cw1 * 1.6f), ey + iy1 + 0.09f, ez + s1 * (rad + cw1 * 1.6f),
                            ex + c1 * (rad + cw1 * 0.5f), ey + iy1 + 0.04f, ez + s1 * (rad + cw1 * 0.5f),
                            255, 255, 255, (int) (245 * fade));
                    }
                }
                case STARBURST -> {
                    int spikes = 8;
                    float outer = (0.8f + p * 2.1f) * e.scale;
                    float inner = outer * 0.16f;
                    for (int i = 0; i < spikes; i++) {
                        double ang = i * (Math.PI * 2.0 / spikes) + e.yaw + p * 0.6;
                        float dx = (float) Math.cos(ang), dz = (float) Math.sin(ang);
                        float pxv = -dz * inner, pzv = dx * inner;
                        SLFMeshLib.quadColor(buf, m,
                            ex - pxv, ey, ez - pzv,
                            ex + dx * outer, ey + (i % 2 == 0 ? outer * 0.55f : -outer * 0.35f), ez + dz * outer,
                            ex + pxv, ey, ez + pzv,
                            ex, ey + 0.05f, ez,
                            i % 2 == 0 ? 255 : cr, i % 2 == 0 ? 255 : cg, i % 2 == 0 ? 255 : cb,
                            (int) (235 * fade));
                    }
                }
                case SHOCKWAVE_RING -> {
                    float rad = (0.6f + p * 4.2f) * e.scale;
                    float w = (0.48f - p * 0.32f) * e.scale;
                    int segs = 24;
                    for (int i = 0; i < segs; i++) {
                        double a0 = 2.0 * Math.PI * i / segs;
                        double a1 = 2.0 * Math.PI * (i + 1) / segs;
                        float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                        float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                        SLFMeshLib.quadColor(buf, m,
                            ex + c0 * rad, ey + 0.08f, ez + s0 * rad,
                            ex + c0 * (rad + w), ey + 0.22f, ez + s0 * (rad + w),
                            ex + c1 * (rad + w), ey + 0.22f, ez + s1 * (rad + w),
                            ex + c1 * rad, ey + 0.08f, ez + s1 * rad,
                            cr, cg, cb, (int) (200 * fade));
                    }
                }
                case MAGIC_CIRCLE -> {
                    float rot = (e.age + pt) * 0.05f;
                    float rad = (1.6f + Math.min(1f, p * 4f) * 1.4f) * e.scale;
                    int alpha = (int) (Math.min(1f, p * 6f) * Math.min(1f, (1f - p) * 4f) * 220f);
                    // Outer ring
                    drawThinRing(buf, m, ex, ey, ez, rad, 0.14f * e.scale, 28, rot, cr, cg, cb, alpha);
                    drawThinRing(buf, m, ex, ey + 0.03f, ez, rad * 0.72f, 0.08f * e.scale, 24, -rot * 1.4f, 255, 255, 255, alpha);
                    // Hexagram spokes (2 rotated equilateral triangles)
                    for (int tri = 0; tri < 2; tri++) {
                        float base = rot + tri * (float) (Math.PI / 3.0);
                        for (int k = 0; k < 3; k++) {
                            double a0 = base + k * (Math.PI * 2.0 / 3.0);
                            double a1 = base + (k + 1) * (Math.PI * 2.0 / 3.0);
                            float x0 = ex + (float) Math.cos(a0) * rad * 0.94f;
                            float z0 = ez + (float) Math.sin(a0) * rad * 0.94f;
                            float x1 = ex + (float) Math.cos(a1) * rad * 0.94f;
                            float z1 = ez + (float) Math.sin(a1) * rad * 0.94f;
                            drawBeam(buf, m, x0, ey + 0.02f, z0, x1, ey + 0.02f, z1, 0.07f * e.scale, cr, cg, cb, alpha);
                        }
                    }
                }
                case LIGHTNING_BOLT -> {
                    int segs = 10;
                    float topY = ey + 15.0f;
                    float prevX = ex, prevY = topY, prevZ = ez;
                    for (int i = 1; i <= segs; i++) {
                        float t = (float) i / segs;
                        float jitter = (i == segs) ? 0f : 1.15f;
                        float curX = ex + (float) Math.sin(e.yaw + i * 2.7 + e.age * 1.3) * jitter;
                        float curY = topY + (ey - topY) * t;
                        float curZ = ez + (float) Math.cos(e.yaw + i * 3.1 - e.age) * jitter;
                        drawVerticalBolt(buf, m, prevX, prevY, prevZ, curX, curY, curZ, 0.28f, cr, cg, cb, (int) (220 * fade));
                        drawVerticalBolt(buf, m, prevX, prevY, prevZ, curX, curY, curZ, 0.11f, 255, 255, 255, (int) (255 * fade));
                        prevX = curX; prevY = curY; prevZ = curZ;
                    }
                }
                case AFTERIMAGE -> {
                    float a = 155f * fade;
                    // Stylized translucent silhouette prism (torso + cloak + head + blade streak)
                    float w = 0.36f, h = 1.85f;
                    float ca = (float) Math.cos(e.yaw), sa = (float) Math.sin(e.yaw);
                    SLFMeshLib.quadColor(buf, m,
                        ex - ca * w, ey, ez - sa * w,
                        ex + ca * w, ey, ez + sa * w,
                        ex + ca * (w * 0.6f), ey + h, ez + sa * (w * 0.6f),
                        ex - ca * (w * 0.6f), ey + h, ez - sa * (w * 0.6f),
                        cr, cg, cb, (int) a);
                    SLFMeshLib.quadColor(buf, m,
                        ex - sa * w, ey, ez + ca * w,
                        ex + sa * w, ey, ez - ca * w,
                        ex + sa * (w * 0.6f), ey + h, ez - ca * (w * 0.6f),
                        ex - sa * (w * 0.6f), ey + h, ez + ca * (w * 0.6f),
                        255, 255, 255, (int) (a * 0.65f));
                }
            }
        }

        tess.end();
        ps.popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** Screen-space manga speed lines and impact flash rendered in HUD pass. */
    public static void renderScreenOverlay(GuiGraphics g, int w, int h) {
        if (flashAlpha > 0.02f) {
            int a = Math.min(180, (int) (flashAlpha * 255f));
            int argb = (a << 24) | (flashColor & 0x00FFFFFF);
            g.fill(0, 0, w, h, argb);
        }
        float speed = speedLinesIntensity;
        if (SLFClientState.animSprintBlend > 0.55f) {
            speed = Math.max(speed, (SLFClientState.animSprintBlend - 0.55f) * 0.65f);
        }
        if (speed <= 0.04f) return;

        int cx = w / 2, cy = h / 2;
        int alpha = Math.min(200, (int) (speed * 200f));
        int lineColor = (alpha << 24) | 0xFFFFFF;
        long time = System.currentTimeMillis() / 55L;
        int count = 20;
        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0 * i / count) + ((time * 7 + i * 13) % 11) * 0.02;
            float r0 = Math.min(w, h) * (0.34f + ((i * 19 + time) % 5) * 0.04f);
            float r1 = Math.max(w, h) * 0.72f;
            int x0 = cx + (int) (Math.cos(ang) * r0);
            int y0 = cy + (int) (Math.sin(ang) * r0);
            int x1 = cx + (int) (Math.cos(ang) * r1);
            int y1 = cy + (int) (Math.sin(ang) * r1);
            // Draw fast crisp stepped line segments using GuiGraphics.fill
            int steps = 6;
            for (int s = 0; s < steps; s++) {
                float t = (float) s / steps;
                int px = (int) (x0 + (x1 - x0) * t);
                int py = (int) (y0 + (y1 - y0) * t);
                int sz = 1 + (s > 3 ? 1 : 0);
                g.fill(px, py, px + sz + 1, py + sz + 1, lineColor);
            }
        }
    }

    private static void drawThinRing(BufferBuilder buf, Matrix4f m,
                                     float cx, float cy, float cz,
                                     float rad, float width, int segs, float rot,
                                     int r, int g, int b, int a) {
        for (int i = 0; i < segs; i++) {
            double a0 = rot + 2.0 * Math.PI * i / segs;
            double a1 = rot + 2.0 * Math.PI * (i + 1) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            SLFMeshLib.quadColor(buf, m,
                cx + c0 * rad, cy, cz + s0 * rad,
                cx + c0 * (rad + width), cy, cz + s0 * (rad + width),
                cx + c1 * (rad + width), cy, cz + s1 * (rad + width),
                cx + c1 * rad, cy, cz + s1 * rad,
                r, g, b, a);
        }
    }

    private static void drawBeam(BufferBuilder buf, Matrix4f m,
                                 float x0, float y0, float z0,
                                 float x1, float y1, float z1,
                                 float w, int r, int g, int b, int a) {
        float dx = x1 - x0, dz = z1 - z0;
        float len = (float) Math.hypot(dx, dz);
        if (len < 1e-4f) return;
        float nx = -dz / len * w, nz = dx / len * w;
        SLFMeshLib.quadColor(buf, m,
            x0 - nx, y0, z0 - nz,
            x0 + nx, y0, z0 + nz,
            x1 + nx, y1, z1 + nz,
            x1 - nx, y1, z1 - nz,
            r, g, b, a);
    }

    private static void drawVerticalBolt(BufferBuilder buf, Matrix4f m,
                                         float x0, float y0, float z0,
                                         float x1, float y1, float z1,
                                         float w, int r, int g, int b, int a) {
        SLFMeshLib.quadColor(buf, m,
            x0 - w, y0, z0, x0 + w, y0, z0,
            x1 + w, y1, z1, x1 - w, y1, z1,
            r, g, b, a);
        SLFMeshLib.quadColor(buf, m,
            x0, y0, z0 - w, x0, y0, z0 + w,
            x1, y1, z1 + w, x1, y1, z1 - w,
            r, g, b, a);
    }

    private SLFAnimeVfxEngine() {}
}
