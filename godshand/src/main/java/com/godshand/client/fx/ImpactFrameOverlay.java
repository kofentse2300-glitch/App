package com.godshand.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;

/**
 * Renders crisp multi-phase anime/cinematic impact frames:
 *  - Phase 1 (first ~2.5 ticks): High-contrast stark black & white radial speed-line flash
 *  - Phase 2 (next ~2.5 ticks): Solarized crimson / molten-gold burst with sharp shock rings
 *  - Phase 3 (decay): Radial chromatic vignette fade
 */
public final class ImpactFrameOverlay {
    public static final int THEME_GOLD = 0;
    public static final int THEME_CRIMSON = 1;

    private static float activeTimer = 0.0f;
    private static float totalDuration = 12.0f;
    private static int theme = THEME_GOLD;
    private static float shakeIntensity = 0.0f;

    private ImpactFrameOverlay() {}

    public static void trigger(int themeId, float durationTicks, float shake) {
        theme = themeId;
        totalDuration = durationTicks;
        activeTimer = durationTicks;
        shakeIntensity = Math.max(shakeIntensity, shake);
    }

    public static void tick(float dtTicks) {
        if (activeTimer > 0.0f) {
            activeTimer = Math.max(0.0f, activeTimer - dtTicks);
        }
        if (shakeIntensity > 0.0f) {
            shakeIntensity = Math.max(0.0f, shakeIntensity - dtTicks * 0.14f);
        }
    }

    public static float getShakeAmount() {
        return shakeIntensity;
    }

    public static void render(int width, int height) {
        if (activeTimer <= 0.01f) return;
        ProceduralTextures.ensureInitialized();

        float elapsed = totalDuration - activeTimer;
        float cx = width * 0.5f;
        float cy = height * 0.5f;
        float maxR = (float) Math.sqrt(cx * cx + cy * cy);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        MeshPrimitives.useAlphaBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();

        if (elapsed < 2.2f) {
            // FRAME 1: Stark stark-white / ink-black comic/anime impact frame with radial speed lines!
            boolean invert = elapsed >= 1.1f;
            float bgR = invert ? 0.02f : 0.98f;
            float bgG = invert ? 0.01f : 0.97f;
            float bgB = invert ? 0.02f : 0.95f;
            float fgR = invert ? 0.98f : 0.03f;
            float fgG = invert ? (theme == THEME_CRIMSON ? 0.14f : 0.90f) : 0.02f;
            float fgB = invert ? (theme == THEME_CRIMSON ? 0.18f : 0.72f) : 0.04f;

            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            buf.vertex(0, height, 0).color(bgR, bgG, bgB, 0.92f).endVertex();
            buf.vertex(width, height, 0).color(bgR, bgG, bgB, 0.92f).endVertex();
            buf.vertex(width, 0, 0).color(bgR, bgG, bgB, 0.92f).endVertex();
            buf.vertex(0, 0, 0).color(bgR, bgG, bgB, 0.92f).endVertex();

            // 38 jagged radial speed spikes piercing inward toward impact core
            int spikes = 38;
            for (int i = 0; i < spikes; i++) {
                double ang = (Math.PI * 2.0 * i) / spikes + (invert ? 0.08 : 0.0);
                double spread = 0.025 + ((i * 7) % 5) * 0.011;
                float inner = maxR * (0.14f + ((i * 13) % 7) * 0.045f);
                float ox1 = cx + (float) Math.cos(ang - spread) * maxR * 1.25f;
                float oy1 = cy + (float) Math.sin(ang - spread) * maxR * 1.25f;
                float ox2 = cx + (float) Math.cos(ang + spread) * maxR * 1.25f;
                float oy2 = cy + (float) Math.sin(ang + spread) * maxR * 1.25f;
                float ix = cx + (float) Math.cos(ang) * inner;
                float iy = cy + (float) Math.sin(ang) * inner;
                buf.vertex(ox1, oy1, 0).color(fgR, fgG, fgB, 0.95f).endVertex();
                buf.vertex(ox2, oy2, 0).color(fgR, fgG, fgB, 0.95f).endVertex();
                buf.vertex(ix, iy, 0).color(fgR, fgG, fgB, 0.95f).endVertex();
                buf.vertex(ix, iy, 0).color(fgR, fgG, fgB, 0.95f).endVertex();
            }
            tess.end();
        } else if (elapsed < 5.0f) {
            // FRAME 2: Solarized crimson / molten-gold flash + dual expanding shock rings
            float t = (elapsed - 2.2f) / 2.8f;
            float fade = (1.0f - t);
            float fr = 1.0f;
            float fg = theme == THEME_CRIMSON ? 0.08f : 0.68f;
            float fb = theme == THEME_CRIMSON ? 0.14f : 0.18f;

            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            buf.vertex(0, height, 0).color(fr, fg, fb, fade * 0.62f).endVertex();
            buf.vertex(width, height, 0).color(fr, fg, fb, fade * 0.62f).endVertex();
            buf.vertex(width, 0, 0).color(fr, fg, fb, fade * 0.62f).endVertex();
            buf.vertex(0, 0, 0).color(fr, fg, fb, fade * 0.62f).endVertex();
            tess.end();

            MeshPrimitives.useAdditiveBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, ProceduralTextures.SHOCK_RING);
            float ringR = maxR * (0.35f + t * 1.15f);
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            buf.vertex(cx - ringR, cy + ringR, 0).uv(0, 1).color(1.0f, 0.95f, 0.85f, fade * 0.9f).endVertex();
            buf.vertex(cx + ringR, cy + ringR, 0).uv(1, 1).color(1.0f, 0.95f, 0.85f, fade * 0.9f).endVertex();
            buf.vertex(cx + ringR, cy - ringR, 0).uv(1, 0).color(1.0f, 0.95f, 0.85f, fade * 0.9f).endVertex();
            buf.vertex(cx - ringR, cy - ringR, 0).uv(0, 0).color(1.0f, 0.95f, 0.85f, fade * 0.9f).endVertex();
            tess.end();
        } else {
            // FRAME 3: Dramatic colored radial vignette decay
            float fade = Mth.clamp(activeTimer / (totalDuration - 5.0f), 0.0f, 1.0f);
            float vr = theme == THEME_CRIMSON ? 0.68f : 0.95f;
            float vg = theme == THEME_CRIMSON ? 0.03f : 0.42f;
            float vb = theme == THEME_CRIMSON ? 0.06f : 0.08f;
            float alpha = fade * fade * 0.38f;
            buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            buf.vertex(0, height, 0).color(vr, vg, vb, alpha).endVertex();
            buf.vertex(width, height, 0).color(vr, vg, vb, alpha).endVertex();
            buf.vertex(width, 0, 0).color(vr, vg, vb, alpha).endVertex();
            buf.vertex(0, 0, 0).color(vr, vg, vb, alpha).endVertex();
            tess.end();
        }

        MeshPrimitives.useAlphaBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}
