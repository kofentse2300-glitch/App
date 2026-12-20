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
 * Renders the dynamic animated wave mesh, rolling seafoam crests, breeze sheen,
 * and towering tsunami fronts around the camera using Deepwake's custom shader loader
 * (with automatic safe fallback if custom shaders fail to compile).
 */
public final class OceanSurfaceRenderer {
    private static final int GRID_RADIUS = 16; // 32x32 wave cells around camera
    private static final float CELL_SIZE = 3.0f;

    private OceanSurfaceRenderer() {}

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vec3 cam = event.getCamera().getPosition();
        OceanWeatherEngine.WeatherState weather = ClientWeatherState.get();
        double timeTicks = mc.level.getGameTime() + event.getPartialTick();

        float snapX = (float) (Math.floor(cam.x / CELL_SIZE) * CELL_SIZE);
        float snapZ = (float) (Math.floor(cam.z / CELL_SIZE) * CELL_SIZE);

        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        ShaderInstance custom = DeepwakeShaderLoader.getOceanShader();
        if (custom != null) {
            RenderSystem.setShader(() -> custom);
            if (custom.getUniform("DeepwakeTime") != null) {
                custom.getUniform("DeepwakeTime").set((float) (timeTicks * 0.05));
            }
            if (custom.getUniform("WindStrength") != null) {
                custom.getUniform("WindStrength").set((float) weather.windStrength);
            }
            if (custom.getUniform("TsunamiAlert") != null) {
                custom.getUniform("TsunamiAlert").set(weather.isTsunamiLive(timeTicks) ? 1.0f : 0.0f);
            }
        } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
        }

        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, custom != null ? DefaultVertexFormat.POSITION_COLOR_TEX : DefaultVertexFormat.POSITION_COLOR);

        var mat = ps.last().pose();
        for (int gx = -GRID_RADIUS; gx < GRID_RADIUS; gx++) {
            float x0 = snapX + gx * CELL_SIZE;
            float x1 = x0 + CELL_SIZE;
            for (int gz = -GRID_RADIUS; gz < GRID_RADIUS; gz++) {
                float z0 = snapZ + gz * CELL_SIZE;
                float z1 = z0 + CELL_SIZE;

                float y00 = (float) OceanWeatherEngine.sampleWaveHeight(x0, z0, timeTicks, weather);
                float y10 = (float) OceanWeatherEngine.sampleWaveHeight(x1, z0, timeTicks, weather);
                float y11 = (float) OceanWeatherEngine.sampleWaveHeight(x1, z1, timeTicks, weather);
                float y01 = (float) OceanWeatherEngine.sampleWaveHeight(x0, z1, timeTicks, weather);

                float avgH = (y00 + y10 + y11 + y01) * 0.25f - (float) OceanWeatherEngine.SEA_LEVEL;
                float foam = Math.max(0.0f, Math.min(1.0f, (avgH - 0.35f) * 0.48f));
                float r = 0.06f + foam * 0.78f;
                float g = 0.32f + foam * 0.62f;
                float b = 0.56f + foam * 0.40f;
                float a = 0.36f + foam * 0.28f;

                if (custom != null) {
                    buf.vertex(mat, x0, y00 + 0.08f, z0).color(r, g, b, a).uv(0f, 0f).endVertex();
                    buf.vertex(mat, x1, y10 + 0.08f, z0).color(r, g, b, a).uv(1f, 0f).endVertex();
                    buf.vertex(mat, x1, y11 + 0.08f, z1).color(r, g, b, a).uv(1f, 1f).endVertex();
                    buf.vertex(mat, x0, y01 + 0.08f, z1).color(r, g, b, a).uv(0f, 1f).endVertex();
                } else {
                    buf.vertex(mat, x0, y00 + 0.08f, z0).color(r, g, b, a).endVertex();
                    buf.vertex(mat, x1, y10 + 0.08f, z0).color(r, g, b, a).endVertex();
                    buf.vertex(mat, x1, y11 + 0.08f, z1).color(r, g, b, a).endVertex();
                    buf.vertex(mat, x0, y01 + 0.08f, z1).color(r, g, b, a).endVertex();
                }
            }
        }
        tess.end();

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        ps.popPose();
    }
}
