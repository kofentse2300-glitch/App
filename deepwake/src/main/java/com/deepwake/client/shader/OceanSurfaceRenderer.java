package com.deepwake.client.shader;

import com.deepwake.client.ClientWeatherState;
import com.deepwake.core.OceanWeatherEngine;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/**
 * High-visibility, zero-allocation rolling ocean wave, seafoam crest, breeze ribbon,
 * and tsunami wall renderer tuned for Zalith Launcher 2 (Mali-G51 / gl4es) AND desktop GL.
 *
 * Precomputes each vertex wave height ONCE per frame (4x fewer trig calls than per-quad sampling)
 * and renders crests well above vanilla sea level so waves are unmistakable with zero Z-fighting.
 */
public final class OceanSurfaceRenderer {
    // Reusable scratch buffers to eliminate GC stutter on Android ARM CPUs
    private static final int MAX_DIM = 32;
    private static final float[] HEIGHTS = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] FOAM = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] RCOL = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] GCOL = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] BCOL = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];
    private static final float[] ACOL = new float[(MAX_DIM + 1) * (MAX_DIM + 1)];

    private OceanSurfaceRenderer() {}

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vec3 cam = event.getCamera().getPosition();
        // Skip surface wave mesh only if player is deep in a cave/nether
        if (mc.level.dimensionType().hasCeiling() || cam.y < 12.0 || cam.y > 195.0) return;

        boolean mobile = DeepwakeShaderLoader.isMobileOrGl4es();
        int radius = mobile ? 11 : 15;          // 22x22 = 484 quads on Zalith mobile; 30x30 on PC
        float cell = mobile ? 4.5f : 3.5f;      // Covers ~100x100 blocks of rolling ocean around player
        int size = radius * 2;
        int stride = size + 1;

        OceanWeatherEngine.WeatherState weather = ClientWeatherState.get();
        double timeTicks = mc.level.getGameTime() + event.getPartialTick();
        boolean tsunamiLive = weather.isTsunamiLive(timeTicks);
        float snapX = (float) (Math.floor(cam.x / cell) * cell);
        float snapZ = (float) (Math.floor(cam.z / cell) * cell);

        // Night/day ambient ocean tint derived cleanly from sky angle
        float sunElev = (float) Math.cos(mc.level.getTimeOfDay(event.getPartialTick()) * Math.PI * 2.0);
        float daylight = Math.max(0.28f, Math.min(1.0f, sunElev * 0.65f + 0.58f));

        // 1. Precompute vertex grid ONCE per frame (huge FPS boost on Mali-G51!)
        for (int gz = 0; gz <= size; gz++) {
            float wz = snapZ + (gz - radius) * cell;
            for (int gx = 0; gx <= size; gx++) {
                float wx = snapX + (gx - radius) * cell;
                int idx = gz * stride + gx;

                double rawY = OceanWeatherEngine.sampleWaveHeight(wx, wz, timeTicks, weather);
                double rel = rawY - OceanWeatherEngine.SEA_LEVEL;
                // Lift wave mesh above flat vanilla water (Y=63.0) so swells & crests pop cleanly with zero Z-fighting
                float visualY = (float) (OceanWeatherEngine.SEA_LEVEL + 0.28 + rel * 1.45);
                HEIGHTS[idx] = visualY;

                float distNorm = (float) Math.min(1.0, Math.hypot(wx - cam.x, wz - cam.z) / (radius * cell));
                float crest = clamp01((float) ((rel - 0.15) * 0.85));
                if (tsunamiLive && rel > 2.2) {
                    crest = Math.min(1.0f, crest + 0.45f);
                }
                FOAM[idx] = crest;

                // Deep pelagic navy -> vibrant sunlit turquoise -> crisp white crest foam
                float deepR = 0.03f * daylight;
                float deepG = 0.26f * daylight;
                float deepB = 0.54f * daylight;
                float midR = 0.06f * daylight;
                float midG = 0.56f * daylight;
                float midB = 0.78f * daylight;

                float waveBlend = clamp01((float) (rel * 0.45 + 0.45));
                float r = lerp(deepR, midR, waveBlend);
                float g = lerp(deepG, midG, waveBlend);
                float b = lerp(deepB, midB, waveBlend);

                // Horizon Fresnel sky sheen
                float fresnel = distNorm * distNorm * 0.28f * daylight;
                r += fresnel * 0.55f;
                g += fresnel * 0.85f;
                b += fresnel;

                // White-cyan seafoam caps on rolling crests
                float foamMix = crest * crest * 0.90f;
                r = lerp(r, 0.90f * daylight, foamMix);
                g = lerp(g, 0.97f * daylight, foamMix);
                b = lerp(b, 1.00f * daylight, foamMix);

                // Smooth fade out cleanly near horizon edge
                float edgeFade = clamp01((1.0f - distNorm) * 2.6f);
                RCOL[idx] = clamp01(r);
                GCOL[idx] = clamp01(g);
                BCOL[idx] = clamp01(b);
                ACOL[idx] = clamp01((0.52f + crest * 0.36f) * edgeFade);
            }
        }

        // 2. Submit batched quad geometry
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        boolean useCustom = DeepwakeShaderLoader.shouldUseCustomShader();
        if (useCustom) {
            ShaderInstance custom = DeepwakeShaderLoader.getOceanShader();
            RenderSystem.setShader(() -> custom);
            if (custom.getUniform("DeepwakeTime") != null) custom.getUniform("DeepwakeTime").set((float) (timeTicks * 0.05));
            if (custom.getUniform("WindStrength") != null) custom.getUniform("WindStrength").set((float) weather.windStrength);
            if (custom.getUniform("TsunamiAlert") != null) custom.getUniform("TsunamiAlert").set(tsunamiLive ? 1.0f : 0.0f);
        } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
        }

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, useCustom ? DefaultVertexFormat.POSITION_COLOR_TEX : DefaultVertexFormat.POSITION_COLOR);
        var mat = ps.last().pose();

        for (int gz = 0; gz < size; gz++) {
            float z0 = snapZ + (gz - radius) * cell;
            float z1 = z0 + cell;
            for (int gx = 0; gx < size; gx++) {
                float x0 = snapX + (gx - radius) * cell;
                float x1 = x0 + cell;

                int i00 = gz * stride + gx;
                int i10 = i00 + 1;
                int i01 = i00 + stride;
                int i11 = i01 + 1;

                // Keep spawn island dry: skip wave quads strictly inside the tiny starter island core unless a tsunami hits!
                if (!tsunamiLive && Math.abs(x0 + cell * 0.5f) < 12.0f && Math.abs(z0 + cell * 0.5f) < 12.0f) {
                    continue;
                }

                if (useCustom) {
                    buf.vertex(mat, x0, HEIGHTS[i00], z0).color(RCOL[i00], GCOL[i00], BCOL[i00], ACOL[i00]).uv(0f, 0f).endVertex();
                    buf.vertex(mat, x1, HEIGHTS[i10], z0).color(RCOL[i10], GCOL[i10], BCOL[i10], ACOL[i10]).uv(1f, 0f).endVertex();
                    buf.vertex(mat, x1, HEIGHTS[i11], z1).color(RCOL[i11], GCOL[i11], BCOL[i11], ACOL[i11]).uv(1f, 1f).endVertex();
                    buf.vertex(mat, x0, HEIGHTS[i01], z1).color(RCOL[i01], GCOL[i01], BCOL[i01], ACOL[i01]).uv(0f, 1f).endVertex();
                } else {
                    buf.vertex(mat, x0, HEIGHTS[i00], z0).color(RCOL[i00], GCOL[i00], BCOL[i00], ACOL[i00]).endVertex();
                    buf.vertex(mat, x1, HEIGHTS[i10], z0).color(RCOL[i10], GCOL[i10], BCOL[i10], ACOL[i10]).endVertex();
                    buf.vertex(mat, x1, HEIGHTS[i11], z1).color(RCOL[i11], GCOL[i11], BCOL[i11], ACOL[i11]).endVertex();
                    buf.vertex(mat, x0, HEIGHTS[i01], z1).color(RCOL[i01], GCOL[i01], BCOL[i01], ACOL[i01]).endVertex();
                }
            }
        }
        tess.end();

        // 3. Draw glowing wind breeze ribbons across the sky/surface (cheap GL quads, zero shader dependency!)
        double wx = weather.windDirX();
        double wz = weather.windDirZ();
        double rx = -wz;
        double rz = wx;
        float speed = (float) (timeTicks * (0.28 + weather.windStrength * 0.22));
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int streaks = mobile ? 10 : 18;
        for (int s = 0; s < streaks; s++) {
            float hashA = ((s * 37) % 100) / 100.0f - 0.5f;
            float hashB = ((s * 73) % 100) / 100.0f - 0.5f;
            double travel = ((speed + s * 7.3) % 52.0) - 26.0;
            double baseX = snapX + wx * travel + rx * (hashA * 46.0);
            double baseZ = snapZ + wz * travel + rz * (hashA * 46.0);
            float baseY = (float) (OceanWeatherEngine.SEA_LEVEL + 2.2 + (hashB + 0.5) * 4.5);
            double len = 3.5 + weather.windStrength * 3.8;
            float thick = 0.08f;
            float alpha = (float) Math.min(0.45, 0.14 + weather.windStrength * 0.18);

            buf.vertex(mat, (float) (baseX - rx * thick), baseY, (float) (baseZ - rz * thick)).color(0.85f, 0.96f, 1.0f, alpha).endVertex();
            buf.vertex(mat, (float) (baseX + rx * thick), baseY, (float) (baseZ + rz * thick)).color(0.85f, 0.96f, 1.0f, alpha).endVertex();
            buf.vertex(mat, (float) (baseX + wx * len + rx * thick), baseY, (float) (baseZ + wz * len + rz * thick)).color(0.85f, 0.96f, 1.0f, 0.0f).endVertex();
            buf.vertex(mat, (float) (baseX + wx * len - rx * thick), baseY, (float) (baseZ + wz * len - rz * thick)).color(0.85f, 0.96f, 1.0f, 0.0f).endVertex();
        }
        tess.end();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        ps.popPose();
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
