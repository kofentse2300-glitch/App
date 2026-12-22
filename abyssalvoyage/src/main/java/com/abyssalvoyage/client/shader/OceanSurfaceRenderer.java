package com.abyssalvoyage.client.shader;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.client.ClientWeatherState;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Draws the animated ocean. Primary path: a clipmap grid displaced on the GPU by the same wave function
 * the physics uses. Fallback path: a coarse CPU mesh. Vanilla flat water faces are hidden meanwhile.
 */
public final class OceanSurfaceRenderer {
    private static final double TWO_PI = Math.PI * 2.0;

    private static VertexBuffer gpuMesh;
    private static boolean meshMobile;
    private static double snapSize;
    private static int errorFrames;
    private static boolean announcedFallback;

    private OceanSurfaceRenderer() {}

    public static void release() {
        if (gpuMesh != null) {
            gpuMesh.close();
            gpuMesh = null;
        }
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD || !OceanVisualState.isEnabled()) return;
        try {
            ShaderInstance shader = AbyssalVoyageShaderLoader.getOceanShader();
            if (shader != null && AbyssalVoyageShaderLoader.shouldUseCustomShader()) {
                drawGpu(event, mc, level, shader);
            } else {
                drawCpu(event, mc, level);
            }
        } catch (Throwable t) {
            AbyssalVoyageMod.LOGGER.error("Ocean renderer failed, falling back", t);
            AbyssalVoyageShaderLoader.setMode(AbyssalVoyageShaderLoader.ShaderMode.COMPAT);
            RenderSystem.enableCull();
        }
    }

    // ------------------------------------------------------------------ GPU path

    private static void buildMesh(boolean mobile) {
        release();
        meshMobile = mobile;
        // {cell size, half extent}
        double[][] levels = mobile
                ? new double[][]{{2, 32}, {4, 64}, {8, 128}, {16, 256}, {32, 512}}
                : new double[][]{{1, 32}, {2, 64}, {4, 128}, {8, 256}, {16, 512}};
        snapSize = levels[levels.length - 1][0];
        BufferBuilder bb = new BufferBuilder(1 << 20);
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int l = 0; l < levels.length; l++) {
            double cell = levels[l][0];
            double half = levels[l][1];
            double inner = l == 0 ? 0 : levels[l - 1][1];
            int n = (int) Math.round(half * 2 / cell);
            for (int zi = 0; zi < n; zi++) {
                for (int xi = 0; xi < n; xi++) {
                    double x0 = -half + xi * cell, z0 = -half + zi * cell;
                    double x1 = x0 + cell, z1 = z0 + cell;
                    if (l > 0 && x0 >= -inner && x1 <= inner && z0 >= -inner && z1 <= inner) continue;
                    bb.vertex(x0, 0, z0).endVertex();
                    bb.vertex(x0, 0, z1).endVertex();
                    bb.vertex(x1, 0, z1).endVertex();
                    bb.vertex(x1, 0, z0).endVertex();
                }
            }
        }
        gpuMesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
        gpuMesh.bind();
        gpuMesh.upload(bb.end());
        VertexBuffer.unbind();
    }

    private static void u4(ShaderInstance s, String name, float a, float b, float c, float d) {
        var u = s.getUniform(name);
        if (u != null) u.set(a, b, c, d);
    }

    private static void drawGpu(RenderLevelStageEvent event, Minecraft mc, ClientLevel level, ShaderInstance shader) {
        boolean mobile = AbyssalVoyageShaderLoader.isMobileOrGl4es();
        if (gpuMesh == null || meshMobile != mobile) buildMesh(mobile);

        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        double ticks = level.getGameTime() + partial;
        OceanWeatherEngine.WeatherState ws = ClientWeatherState.get();
        double t = ticks * 0.05;

        double gx = Math.floor(cam.x / snapSize) * snapSize;
        double gz = Math.floor(cam.z / snapSize) * snapSize;

        u4(shader, "Wind", (float) ws.windDirX(), (float) ws.windDirZ(),
                (float) (ws.waveIntensity * OceanWeatherEngine.WAVE_RELIEF), (float) ws.windStrength);
        u4(shader, "Phases",
                (float) wrap(t * (1.25 + ws.windStrength * 0.45)), (float) wrap(t * 1.75),
                (float) wrap(t * 2.35), (float) wrap(t * 3.10));
        boolean live = ws.isTsunamiLive(ticks);
        double elapsed = ticks - ws.tsunamiStartTick;
        double progress = elapsed / ws.tsunamiDurationTicks;
        double env = Math.max(0.0, Math.min(1.0, progress / 0.12) * Math.min(1.0, (1.0 - progress) / 0.18));
        double along0 = -(ws.tsunamiOriginX * ws.tsunamiDirX + ws.tsunamiOriginZ * ws.tsunamiDirZ);
        u4(shader, "TsA", live ? 1f : 0f, (float) ws.tsunamiDirX, (float) ws.tsunamiDirZ, (float) along0);
        u4(shader, "TsB", (float) ws.tsunamiFrontDistance(ticks), (float) ws.tsunamiHeight, (float) env,
                (float) OceanWeatherEngine.TSUNAMI_HALF_WIDTH);
        u4(shader, "Cam", (float) cam.x, (float) cam.y, (float) cam.z, (float) OceanWeatherEngine.SEA_LEVEL);
        u4(shader, "Grid", (float) gx, (float) gz, 0f, (float) (t % 3600.0));

        float phi = level.getTimeOfDay(partial) * (float) TWO_PI;
        float sunX = -Mth.sin(phi), sunY = Mth.cos(phi);
        float day = Mth.clamp(sunY * 1.3f + 0.2f, 0f, 1f);
        float rain = level.getRainLevel(partial);
        Vec3 sky = level.getSkyColor(cam, partial);
        u4(shader, "Sun", sunX, sunY, 0f, day * (1f - 0.5f * rain));
        u4(shader, "Sky", (float) sky.x, (float) sky.y, (float) sky.z, Math.max(rain, level.getThunderLevel(partial)));
        float alert = live ? 1f : (ws.phase == OceanWeatherEngine.WeatherPhase.SQUALL ? 0.4f : 0f);
        float foam = (float) Math.min(2.0, 0.9 + ws.waveIntensity * 0.45);
        var pack = AbyssalVoyageShaderLoader.getActivePack();
        float bright = pack == null ? 1.0f : (float) pack.waveBrightness;
        if (pack != null) foam *= (float) pack.foamIntensity / 1.35f;
        u4(shader, "Tint", foam, bright, alert, 0f);

        com.abyssalvoyage.entity.CustomShipEntity near = null;
        for (var e : level.entitiesForRendering()) {
            if (e instanceof com.abyssalvoyage.entity.CustomShipEntity s && s.getBody() != null
                    && (near == null || s.distanceToSqr(cam) < near.distanceToSqr(cam))) near = s;
        }
        if (near != null && !near.isCapsized() && near.getY() > OceanWeatherEngine.SEA_LEVEL - 2.0) {
            var body = near.getBody();
            double[] c = new double[3];
            body.localToWorld(body.g.sx * 0.5, body.g.cy, body.g.sz * 0.5, c);
            double yaw = body.yaw();
            u4(shader, "Hull", (float) c[0], (float) c[2], (float) Math.cos(yaw), (float) -Math.sin(yaw));
            u4(shader, "HullSize", body.g.sx * 0.5f - 0.15f, body.g.sz * 0.5f - 0.15f, 0f, 0f);
        } else {
            u4(shader, "HullSize", 0f, 0f, 0f, 0f);
        }

        Matrix4f mv = new Matrix4f(event.getPoseStack().last().pose());
        mv.translate((float) (gx - cam.x), (float) (OceanWeatherEngine.SEA_LEVEL - cam.y), (float) (gz - cam.z));

        while (GL11.glGetError() != GL11.GL_NO_ERROR) { /* drain unrelated errors */ }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        gpuMesh.bind();
        gpuMesh.drawWithShader(mv, event.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.enableCull();

        if (GL11.glGetError() != GL11.GL_NO_ERROR) {
            if (++errorFrames >= 3) {
                AbyssalVoyageMod.LOGGER.error("GL errors while drawing the ocean shader; switching to compatibility mode");
                AbyssalVoyageShaderLoader.setMode(AbyssalVoyageShaderLoader.ShaderMode.COMPAT);
                announce(mc, "§e[Abyssal Voyage] Ocean shader failed on this GPU - using compatibility mode.");
            }
        } else {
            errorFrames = 0;
        }
    }

    private static double wrap(double v) {
        double r = v % TWO_PI;
        return r < 0 ? r + TWO_PI : r;
    }

    private static void announce(Minecraft mc, String msg) {
        if (announcedFallback) return;
        announcedFallback = true;
        if (mc.player != null) mc.gui.getChat().addMessage(Component.literal(msg));
    }

    // ------------------------------------------------------------------ CPU fallback

    private static void drawCpu(RenderLevelStageEvent event, Minecraft mc, ClientLevel level) {
        Vec3 cam = event.getCamera().getPosition();
        double ticks = level.getGameTime() + event.getPartialTick();
        OceanWeatherEngine.WeatherState ws = ClientWeatherState.get();
        final double cell = 6.0;
        final int n = 40;
        double gx = Math.floor(cam.x / cell) * cell;
        double gz = Math.floor(cam.z / cell) * cell;
        float day = Mth.clamp(Mth.cos(level.getTimeOfDay(event.getPartialTick()) * (float) TWO_PI) * 1.3f + 0.2f, 0.15f, 1f);
        Matrix4f m = event.getPoseStack().last().pose();

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        double[] hs = new double[(n + 1) * (n + 1)];
        for (int zi = 0; zi <= n; zi++)
            for (int xi = 0; xi <= n; xi++)
                hs[zi * (n + 1) + xi] = OceanWeatherEngine.sampleWaveHeight(gx + (xi - n / 2) * cell, gz + (zi - n / 2) * cell, ticks, ws);
        for (int zi = 0; zi < n; zi++) {
            for (int xi = 0; xi < n; xi++) {
                double x0 = gx + (xi - n / 2) * cell, z0 = gz + (zi - n / 2) * cell;
                double h00 = hs[zi * (n + 1) + xi], h10 = hs[zi * (n + 1) + xi + 1];
                double h01 = hs[(zi + 1) * (n + 1) + xi], h11 = hs[(zi + 1) * (n + 1) + xi + 1];
                double avg = (h00 + h10 + h01 + h11) * 0.25;
                float shade = (float) Mth.clamp(0.55 + (avg - OceanWeatherEngine.SEA_LEVEL) * 0.12, 0.25, 1.0) * day;
                float r = 0.05f + 0.20f * shade, g = 0.22f + 0.35f * shade, b = 0.35f + 0.45f * shade;
                float a = 0.85f;
                put(bb, m, x0 - cam.x, h00 - cam.y, z0 - cam.z, r, g, b, a);
                put(bb, m, x0 - cam.x, h01 - cam.y, z0 + cell - cam.z, r, g, b, a);
                put(bb, m, x0 + cell - cam.x, h11 - cam.y, z0 + cell - cam.z, r, g, b, a);
                put(bb, m, x0 + cell - cam.x, h10 - cam.y, z0 - cam.z, r, g, b, a);
            }
        }
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.enableCull();
    }

    private static void put(BufferBuilder bb, Matrix4f m, double x, double y, double z, float r, float g, float b, float a) {
        bb.vertex(m, (float) x, (float) y, (float) z).color(r, g, b, a).endVertex();
    }
}
